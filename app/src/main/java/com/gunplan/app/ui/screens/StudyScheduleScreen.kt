package com.gunplan.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.gunplan.app.data.StudyBlock
import com.gunplan.app.ui.components.EmptyStateCard
import com.gunplan.app.ui.util.DateTimeUtils
import java.time.LocalDate

@Composable
fun StudyScheduleScreen(
    selectedDayOfWeek: Int,
    allStudyBlocks: List<StudyBlock>,
    onSelectDay: (Int) -> Unit,
    onAddBlock: () -> Unit,
    onEditBlock: (StudyBlock) -> Unit,
    onToggleBlock: (String, String) -> Unit,
    onCopyDay: (Int, Int) -> Unit
) {
    val todayDow = LocalDate.now().dayOfWeek.value
    val activeDateIsoForDay = DateTimeUtils.dateIsoForDayOfCurrentWeek(selectedDayOfWeek)

    val dayBlocks = allStudyBlocks
        .filter { it.dayOfWeek == selectedDayOfWeek }
        .sortedBy { it.startMinute }

    val dayTotalMinutes = dayBlocks.sumOf { (it.endMinute - it.startMinute).coerceAtLeast(0) }
    val dayCompletedCount = dayBlocks.count { it.completedDates.contains(activeDateIsoForDay) }
    val weeklyTotalMinutes = allStudyBlocks.sumOf { (it.endMinute - it.startMinute).coerceAtLeast(0) }

    var showCopyDialog by remember { mutableStateOf(false) }

    if (showCopyDialog) {
        AlertDialog(
            onDismissRequest = { showCopyDialog = false },
            title = { Text("${DateTimeUtils.dayNameFull(selectedDayOfWeek)} Programını Kopyala") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Bu gündeki tüm ders bloklarını hangi güne kopyalamak istiyorsun?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    (1..7).filter { it != selectedDayOfWeek }.forEach { targetDow ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable {
                                    onCopyDay(selectedDayOfWeek, targetDow)
                                    showCopyDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = DateTimeUtils.dayNameFull(targetDow),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showCopyDialog = false }) { Text("İptal") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header + Day selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Ders Çalışma Programı",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${DateTimeUtils.dayNameFull(selectedDayOfWeek)} • Haftalık ${DateTimeUtils.formatDuration(weeklyTotalMinutes)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (dayBlocks.isNotEmpty()) {
                    IconButton(onClick = { showCopyDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Günü Kopyala",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Weekday pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                (1..7).forEach { dow ->
                    val isSelected = dow == selectedDayOfWeek
                    val isToday = dow == todayDow
                    val count = allStudyBlocks.count { it.dayOfWeek == dow }
                    Column(
                        modifier = Modifier
                            .width(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else -> MaterialTheme.colorScheme.surfaceContainer
                                }
                            )
                            .clickable { onSelectDay(dow) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = DateTimeUtils.dayNameShort(dow),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (count > 0) "$count" else "·",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Summary metrics row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudyStatChip(
                    label = "Bugünkü Süre",
                    value = if (dayTotalMinutes == 0) "0 dk" else DateTimeUtils.formatDuration(dayTotalMinutes),
                    accent = Color(0xFF8B5CF6),
                    modifier = Modifier.weight(1f)
                )
                StudyStatChip(
                    label = "Oturum",
                    value = "$dayCompletedCount / ${dayBlocks.size}",
                    accent = Color(0xFF10B981),
                    modifier = Modifier.weight(1f)
                )
                StudyStatChip(
                    label = "Haftalık Plan",
                    value = if (weeklyTotalMinutes == 0) "0 dk" else DateTimeUtils.formatDuration(weeklyTotalMinutes),
                    accent = Color(0xFF3B82F6),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (dayBlocks.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.School,
                        title = "${DateTimeUtils.dayNameFull(selectedDayOfWeek)} için ders bloğu yok",
                        subtitle = "Günün hangi saatinde hangi derse çalışacağını ekle; her hafta düzenli takip et ve bildirim al.",
                        actionLabel = "+ Ders Bloğu Ekle",
                        onAction = onAddBlock
                    )
                }
            } else {
                items(dayBlocks, key = { it.id }) { block ->
                    val isDone = block.completedDates.contains(activeDateIsoForDay)
                    StudyBlockCard(
                        block = block,
                        isDone = isDone,
                        onToggle = { onToggleBlock(block.id, activeDateIsoForDay) },
                        onClick = { onEditBlock(block) }
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(84.dp)) }
        }
    }
}

@Composable
private fun StudyStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1
        )
    }
}

@Composable
private fun StudyBlockCard(
    block: StudyBlock,
    isDone: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit
) {
    val accent = Color(block.colorHex)
    val duration = (block.endMinute - block.startMinute).coerceAtLeast(15)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (isDone) MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surfaceContainer
            )
            .border(1.dp, accent.copy(alpha = if (isDone) 0.2f else 0.42f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left Time Box
        Column(
            modifier = Modifier
                .width(68.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.16f))
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = DateTimeUtils.formatMinute(block.startMinute),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = DateTimeUtils.formatMinute(block.endMinute),
                style = MaterialTheme.typography.labelSmall,
                color = accent.copy(alpha = 0.85f)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = block.subject,
                style = MaterialTheme.typography.titleLarge,
                color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (block.topic.isNotBlank()) {
                Text(
                    text = block.topic,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = DateTimeUtils.formatDuration(duration),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (block.reminderEnabled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${block.reminderMinutesBefore} dk önce",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (isDone) accent else Color.Transparent)
                .border(2.dp, if (isDone) accent else MaterialTheme.colorScheme.outline, CircleShape)
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            if (isDone) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Tamamlandı",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

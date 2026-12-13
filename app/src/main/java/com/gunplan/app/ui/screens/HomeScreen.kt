package com.gunplan.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.AddAlarm
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gunplan.app.data.AppData
import com.gunplan.app.data.HourlyTask
import com.gunplan.app.data.ImportantEvent
import com.gunplan.app.data.StudyBlock
import com.gunplan.app.data.ThemeMode
import com.gunplan.app.ui.components.CategoryBadge
import com.gunplan.app.ui.components.EmptyStateCard
import com.gunplan.app.ui.components.PriorityBadge
import com.gunplan.app.ui.components.SectionHeader
import com.gunplan.app.ui.components.color
import com.gunplan.app.ui.util.DateTimeUtils
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun HomeScreen(
    data: AppData,
    isCloudConnected: Boolean,
    isSyncing: Boolean,
    onSyncClick: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onQuickAddTask: () -> Unit,
    onQuickAddEvent: () -> Unit,
    onQuickAddStudy: () -> Unit,
    onQuickBackup: () -> Unit,
    onNavigateDaily: () -> Unit,
    onNavigateEvents: () -> Unit,
    onNavigateStudy: () -> Unit,
    onToggleTask: (String) -> Unit,
    onEditTask: (HourlyTask) -> Unit,
    onEditEvent: (ImportantEvent) -> Unit,
    onToggleStudyBlock: (String, String) -> Unit,
    onEditStudyBlock: (StudyBlock) -> Unit
) {
    val today = LocalDate.now()
    val todayIso = DateTimeUtils.formatIso(today)
    val todayDow = today.dayOfWeek.value
    val nowMinute = LocalTime.now().hour * 60 + LocalTime.now().minute

    val todayTasks = data.hourlyTasks
        .filter { it.dateIso == todayIso }
        .sortedBy { it.startMinute }
    val completedTasksCount = todayTasks.count { it.isCompleted }
    val progressRatio = if (todayTasks.isEmpty()) 0f else completedTasksCount.toFloat() / todayTasks.size

    val nextTask = todayTasks.firstOrNull { !it.isCompleted && it.endMinute >= nowMinute }
        ?: todayTasks.firstOrNull { !it.isCompleted }

    val todayStudyBlocks = data.studyBlocks
        .filter { it.dayOfWeek == todayDow }
        .sortedBy { it.startMinute }
    val todayStudyMinutes = todayStudyBlocks.sumOf { (it.endMinute - it.startMinute).coerceAtLeast(0) }
    val todayStudyCompleted = todayStudyBlocks.count { it.completedDates.contains(todayIso) }

    val nowMillis = System.currentTimeMillis()
    val upcomingEvents = data.importantEvents
        .filter { !it.isDone && DateTimeUtils.toEpochMillis(it.dateIso, it.timeMinute) >= nowMillis - 3_600_000L }
        .sortedBy { DateTimeUtils.toEpochMillis(it.dateIso, it.timeMinute) }
        .take(5)

    val animatedProgress by animateFloatAsState(
        targetValue = progressRatio,
        animationSpec = tween(durationMillis = 600),
        label = "home_progress"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${DateTimeUtils.greetingForHour()} 👋",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = DateTimeUtils.formatTurkishDateFull(today),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onSyncClick,
                        enabled = !isSyncing,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        } else {
                            Icon(
                                imageVector = if (isCloudConnected) Icons.Rounded.Sync else Icons.Rounded.CloudOff,
                                contentDescription = "Bulut Eşitle",
                                tint = if (isCloudConnected) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Icon(
                            imageVector = if (data.themeMode == ThemeMode.LIGHT) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = "Tema Değiştir",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Ayarlar & İstatistik",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Quick Actions (Hızlı Erişim)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.AddAlarm,
                    label = "Görev Ekle",
                    accent = Color(0xFF6366F1),
                    onClick = onQuickAddTask,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.EventAvailable,
                    label = "Önemli Gün",
                    accent = Color(0xFFF97316),
                    onClick = onQuickAddEvent,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.School,
                    label = "Ders Ekle",
                    accent = Color(0xFF8B5CF6),
                    onClick = onQuickAddStudy,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Backup,
                    label = "Yedekle",
                    accent = Color(0xFF10B981),
                    onClick = onQuickBackup,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Today's Progress Hero Card
        item {
            val primaryColor = MaterialTheme.colorScheme.primary
            val trackColor = MaterialTheme.colorScheme.outlineVariant
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                MaterialTheme.colorScheme.surfaceContainer
                            )
                        )
                    )
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
                    .clickable(onClick = onNavigateDaily)
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bugünkü İlerleme",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (todayTasks.isEmpty()) {
                                    "Bugün henüz saatlik görev planlamadın."
                                } else {
                                    "$completedTasksCount / ${todayTasks.size} saatlik görev tamamlandı"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (todayStudyBlocks.isEmpty()) {
                                    "Ders programı: Bugün boş"
                                } else {
                                    "Ders: $todayStudyCompleted/${todayStudyBlocks.size} oturum • ${DateTimeUtils.formatDuration(todayStudyMinutes)}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        Box(
                            modifier = Modifier.size(68.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = primaryColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedProgress,
                                    useCenter = false,
                                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Text(
                                text = "%${(animatedProgress * 100).toInt()}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (nextTask != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                                .clickable { onEditTask(nextTask) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(nextTask.category.color())
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Sıradaki • ${DateTimeUtils.formatMinute(nextTask.startMinute)} - ${DateTimeUtils.formatMinute(nextTask.endMinute)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = nextTask.category.color(),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = nextTask.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f))
                                    .clickable { onToggleTask(nextTask.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Tamamla",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Upcoming Countdowns (En Yakından En Uzağa Doğru)
        item {
            SectionHeader(
                title = "Yaklaşan Geri Sayımlar",
                actionLabel = "Tümünü Gör",
                onAction = onNavigateEvents
            )
        }

        if (upcomingEvents.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.EventAvailable,
                    title = "Yaklaşan önemli gün yok",
                    subtitle = "Sınav, teslim tarihi veya önemli randevularını ekle; en yakından en uzağa burada takip et.",
                    actionLabel = "+ Önemli Gün Ekle",
                    onAction = onQuickAddEvent
                )
            }
        } else {
            items(upcomingEvents, key = { it.id }) { event ->
                HomeCountdownCard(
                    event = event,
                    onClick = { onEditEvent(event) }
                )
            }
        }

        // Today's Study Sessions preview
        item {
            SectionHeader(
                title = "Bugünün Ders Programı",
                actionLabel = "Tüm Hafta",
                onAction = onNavigateStudy
            )
        }

        if (todayStudyBlocks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.School,
                    title = "${DateTimeUtils.dayNameFull(todayDow)} için ders planı yok",
                    subtitle = "Ders Programı sekmesinden hangi saatte hangi derse çalışacağını planlayabilirsin.",
                    actionLabel = "+ Ders Bloğu Ekle",
                    onAction = onQuickAddStudy
                )
            }
        } else {
            items(todayStudyBlocks, key = { it.id }) { block ->
                val isDone = block.completedDates.contains(todayIso)
                HomeStudyRow(
                    block = block,
                    isDone = isDone,
                    onToggle = { onToggleStudyBlock(block.id, todayIso) },
                    onClick = { onEditStudyBlock(block) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeCountdownCard(
    event: ImportantEvent,
    onClick: () -> Unit
) {
    val countdown = DateTimeUtils.computeCountdown(event.dateIso, event.timeMinute)
    val accent = event.priority.color()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(
                width = 1.dp,
                color = if (countdown.isUrgent) accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .width(66.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.16f))
                .padding(vertical = 10.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = countdown.badgeTitle,
                    fontSize = if (countdown.badgeTitle.length > 3) 14.sp else 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    maxLines = 1
                )
                Text(
                    text = countdown.badgeSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PriorityBadge(priority = event.priority)
                CategoryBadge(category = event.category)
            }
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${DateTimeUtils.formatTurkishDateWithYear(DateTimeUtils.parseDate(event.dateIso))} • ${DateTimeUtils.formatMinute(event.timeMinute)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HomeStudyRow(
    block: StudyBlock,
    isDone: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit
) {
    val accent = Color(block.colorHex)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .width(5.dp)
                .height(42.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(accent)
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${DateTimeUtils.formatMinute(block.startMinute)} - ${DateTimeUtils.formatMinute(block.endMinute)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
                if (block.reminderEnabled) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = block.subject,
                style = MaterialTheme.typography.titleMedium,
                color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
            )
            if (block.topic.isNotBlank()) {
                Text(
                    text = block.topic,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box(
            modifier = Modifier
                .size(28.dp)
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
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

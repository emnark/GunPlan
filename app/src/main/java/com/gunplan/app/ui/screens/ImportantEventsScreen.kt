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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.sp
import com.gunplan.app.data.EventPriority
import com.gunplan.app.data.ImportantEvent
import com.gunplan.app.ui.components.CategoryBadge
import com.gunplan.app.ui.components.EmptyStateCard
import com.gunplan.app.ui.components.PriorityBadge
import com.gunplan.app.ui.components.color
import com.gunplan.app.ui.util.DateTimeUtils

private enum class EventFilter(val label: String) {
    UPCOMING("Yaklaşanlar"),
    PAST("Geçmiş"),
    DONE("Tamamlanan")
}

@Composable
fun ImportantEventsScreen(
    events: List<ImportantEvent>,
    onAddEvent: () -> Unit,
    onEditEvent: (ImportantEvent) -> Unit,
    onToggleDone: (String) -> Unit
) {
    var activeFilter by remember { mutableStateOf(EventFilter.UPCOMING) }
    var priorityFilter by remember { mutableStateOf<EventPriority?>(null) }

    val nowMillis = System.currentTimeMillis()
    val filtered = remember(events, activeFilter, priorityFilter, nowMillis) {
        val base = when (activeFilter) {
            EventFilter.UPCOMING -> events
                .filter { !it.isDone && DateTimeUtils.toEpochMillis(it.dateIso, it.timeMinute) >= nowMillis - 3_600_000L }
                .sortedBy { DateTimeUtils.toEpochMillis(it.dateIso, it.timeMinute) } // En yakından en uzağa
            EventFilter.PAST -> events
                .filter { !it.isDone && DateTimeUtils.toEpochMillis(it.dateIso, it.timeMinute) < nowMillis - 3_600_000L }
                .sortedByDescending { DateTimeUtils.toEpochMillis(it.dateIso, it.timeMinute) }
            EventFilter.DONE -> events
                .filter { it.isDone }
                .sortedByDescending { DateTimeUtils.toEpochMillis(it.dateIso, it.timeMinute) }
        }
        if (priorityFilter == null) base else base.filter { it.priority == priorityFilter }
    }

    val upcomingCount = events.count {
        !it.isDone && DateTimeUtils.toEpochMillis(it.dateIso, it.timeMinute) >= nowMillis - 3_600_000L
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text(
                    text = "Önemli Günler & Geri Sayım",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$upcomingCount yaklaşan etkinlik • En yakından en uzağa sıralı",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EventFilter.entries.forEach { tab ->
                    FilterChip(
                        selected = activeFilter == tab,
                        onClick = { activeFilter = tab },
                        label = { Text(tab.label) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = priorityFilter == null,
                    onClick = { priorityFilter = null },
                    label = { Text("Tüm Öncelikler") }
                )
                EventPriority.entries.forEach { p ->
                    FilterChip(
                        selected = priorityFilter == p,
                        onClick = { priorityFilter = if (priorityFilter == p) null else p },
                        label = { Text(p.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = p.color().copy(alpha = 0.2f),
                            selectedLabelColor = p.color()
                        )
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.EventAvailable,
                        title = when (activeFilter) {
                            EventFilter.UPCOMING -> "Yaklaşan önemli gün bulunmuyor"
                            EventFilter.PAST -> "Geçmiş etkinlik yok"
                            EventFilter.DONE -> "Tamamlanan etkinlik yok"
                        },
                        subtitle = "Sınav tarihlerini, proje teslimlerini veya önemli toplantıları ekleyerek geri sayımı takip et.",
                        actionLabel = if (activeFilter == EventFilter.UPCOMING) "+ Önemli Gün Ekle" else null,
                        onAction = if (activeFilter == EventFilter.UPCOMING) onAddEvent else null
                    )
                }
            } else {
                items(filtered, key = { it.id }) { event ->
                    ImportantEventCard(
                        event = event,
                        onToggleDone = { onToggleDone(event.id) },
                        onClick = { onEditEvent(event) }
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(84.dp)) }
        }
    }
}

@Composable
private fun ImportantEventCard(
    event: ImportantEvent,
    onToggleDone: () -> Unit,
    onClick: () -> Unit
) {
    val countdown = DateTimeUtils.computeCountdown(event.dateIso, event.timeMinute)
    val accent = if (event.isDone) MaterialTheme.colorScheme.secondary else event.priority.color()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (event.isDone) MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surfaceContainer
            )
            .border(
                width = 1.dp,
                color = if (!event.isDone && countdown.isUrgent) accent.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .width(72.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(accent.copy(alpha = 0.16f))
                .padding(vertical = 12.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (event.isDone) "BİTTİ" else countdown.badgeTitle,
                    fontSize = if (countdown.badgeTitle.length > 3 || event.isDone) 14.sp else 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    maxLines = 1
                )
                Text(
                    text = if (event.isDone) "Tamam" else countdown.badgeSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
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
                color = if (event.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (event.isDone) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (event.notes.isNotBlank()) {
                Text(
                    text = event.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${DateTimeUtils.formatTurkishDateWithYear(DateTimeUtils.parseDate(event.dateIso))} • ${DateTimeUtils.formatMinute(event.timeMinute)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (event.reminderEnabled && !event.isDone) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (event.isDone) accent else Color.Transparent)
                .border(2.dp, if (event.isDone) accent else MaterialTheme.colorScheme.outline, CircleShape)
                .clickable(onClick = onToggleDone),
            contentAlignment = Alignment.Center
        ) {
            if (event.isDone) {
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

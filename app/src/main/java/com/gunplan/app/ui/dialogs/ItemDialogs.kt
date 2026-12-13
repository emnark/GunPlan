package com.gunplan.app.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.gunplan.app.data.EventPriority
import com.gunplan.app.data.HourlyTask
import com.gunplan.app.data.ImportantEvent
import com.gunplan.app.data.StudyBlock
import com.gunplan.app.data.TaskCategory
import com.gunplan.app.ui.components.PickerChipBox
import com.gunplan.app.ui.components.QuickStudySubjects
import com.gunplan.app.ui.components.SimpleDatePickerDialog
import com.gunplan.app.ui.components.SimpleTimePickerDialog
import com.gunplan.app.ui.components.StudyPalette
import com.gunplan.app.ui.components.color
import com.gunplan.app.ui.util.DateTimeUtils
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HourlyTaskDialog(
    initialTask: HourlyTask?,
    defaultDateIso: String,
    defaultStartMinute: Int = 9 * 60,
    onDismiss: () -> Unit,
    onSave: (HourlyTask) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    var title by remember { mutableStateOf(initialTask?.title ?: "") }
    var notes by remember { mutableStateOf(initialTask?.notes ?: "") }
    var dateIso by remember { mutableStateOf(initialTask?.dateIso ?: defaultDateIso) }
    var startMinute by remember { mutableIntStateOf(initialTask?.startMinute ?: defaultStartMinute) }
    var endMinute by remember {
        mutableIntStateOf(
            initialTask?.endMinute ?: (defaultStartMinute + 60).coerceAtMost(23 * 60 + 59)
        )
    }
    var category by remember { mutableStateOf(initialTask?.category ?: TaskCategory.PERSONAL) }
    var reminderEnabled by remember { mutableStateOf(initialTask?.reminderEnabled ?: true) }
    var reminderMinutesBefore by remember { mutableIntStateOf(initialTask?.reminderMinutesBefore ?: 10) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        SimpleDatePickerDialog(
            initialDateIso = dateIso,
            onDismiss = { showDatePicker = false },
            onConfirm = { dateIso = it; showDatePicker = false }
        )
    }
    if (showStartPicker) {
        SimpleTimePickerDialog(
            initialMinute = startMinute,
            title = "Başlangıç Saati",
            onDismiss = { showStartPicker = false },
            onConfirm = { picked ->
                startMinute = picked
                if (endMinute <= picked) {
                    endMinute = (picked + 60).coerceAtMost(23 * 60 + 59)
                }
                showStartPicker = false
            }
        )
    }
    if (showEndPicker) {
        SimpleTimePickerDialog(
            initialMinute = endMinute,
            title = "Bitiş Saati",
            onDismiss = { showEndPicker = false },
            onConfirm = { picked ->
                endMinute = if (picked > startMinute) picked else (startMinute + 30).coerceAtMost(23 * 60 + 59)
                showEndPicker = false
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initialTask == null) "Saatlik Görev Ekle" else "Görevi Düzenle",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    if (initialTask != null && onDelete != null) {
                        IconButton(onClick = { onDelete(initialTask.id); onDismiss() }) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Sil",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Görev başlığı") },
                    placeholder = { Text("Örn: Spor, Proje toplantısı, Kitap okuma") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Not (isteğe bağlı)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                PickerChipBox(
                    label = "Tarih",
                    value = DateTimeUtils.formatTurkishDateFull(DateTimeUtils.parseDate(dateIso)),
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PickerChipBox(
                        label = "Başlangıç",
                        value = DateTimeUtils.formatMinute(startMinute),
                        onClick = { showStartPicker = true },
                        modifier = Modifier.weight(1f)
                    )
                    PickerChipBox(
                        label = "Bitiş",
                        value = DateTimeUtils.formatMinute(endMinute),
                        onClick = { showEndPicker = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Kategori", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskCategory.entries.forEach { cat ->
                        val selected = cat == category
                        FilterChip(
                            selected = selected,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cat.color().copy(alpha = 0.22f),
                                selectedLabelColor = cat.color()
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text("Bildirim Hatırlatıcısı", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (reminderEnabled) "Saatinden önce bildirim gönder" else "Kapalı",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }

                if (reminderEnabled) {
                    val options = listOf(0 to "Tam saatinde", 10 to "10 dk önce", 30 to "30 dk önce", 60 to "1 saat önce")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        options.forEach { (mins, label) ->
                            FilterChip(
                                selected = reminderMinutesBefore == mins,
                                onClick = { reminderMinutesBefore = mins },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("İptal") }
                    Button(
                        enabled = title.trim().isNotEmpty(),
                        onClick = {
                            onSave(
                                HourlyTask(
                                    id = initialTask?.id ?: UUID.randomUUID().toString(),
                                    dateIso = dateIso,
                                    startMinute = startMinute,
                                    endMinute = endMinute.coerceAtLeast(startMinute + 15),
                                    title = title.trim(),
                                    notes = notes.trim(),
                                    category = category,
                                    isCompleted = initialTask?.isCompleted ?: false,
                                    reminderEnabled = reminderEnabled,
                                    reminderMinutesBefore = reminderMinutesBefore
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Kaydet")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImportantEventDialog(
    initialEvent: ImportantEvent?,
    onDismiss: () -> Unit,
    onSave: (ImportantEvent) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    var title by remember { mutableStateOf(initialEvent?.title ?: "") }
    var notes by remember { mutableStateOf(initialEvent?.notes ?: "") }
    var dateIso by remember {
        mutableStateOf(
            initialEvent?.dateIso ?: DateTimeUtils.formatIso(java.time.LocalDate.now().plusDays(3))
        )
    }
    var timeMinute by remember { mutableIntStateOf(initialEvent?.timeMinute ?: 9 * 60) }
    var priority by remember { mutableStateOf(initialEvent?.priority ?: EventPriority.HIGH) }
    var category by remember { mutableStateOf(initialEvent?.category ?: TaskCategory.PERSONAL) }
    var reminderEnabled by remember { mutableStateOf(initialEvent?.reminderEnabled ?: true) }
    var reminderHoursBefore by remember { mutableIntStateOf(initialEvent?.reminderHoursBefore ?: 24) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        SimpleDatePickerDialog(
            initialDateIso = dateIso,
            onDismiss = { showDatePicker = false },
            onConfirm = { dateIso = it; showDatePicker = false }
        )
    }
    if (showTimePicker) {
        SimpleTimePickerDialog(
            initialMinute = timeMinute,
            title = "Etkinlik Saati",
            onDismiss = { showTimePicker = false },
            onConfirm = { timeMinute = it; showTimePicker = false }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initialEvent == null) "Önemli Gün Ekle" else "Etkinliği Düzenle",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    if (initialEvent != null && onDelete != null) {
                        IconButton(onClick = { onDelete(initialEvent.id); onDismiss() }) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Sil",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Etkinlik başlığı") },
                    placeholder = { Text("Örn: Vize Sınavı, Proje Teslimi, Doğum Günü") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Detay / Not (isteğe bağlı)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PickerChipBox(
                        label = "Tarih",
                        value = DateTimeUtils.formatTurkishDateWithYear(DateTimeUtils.parseDate(dateIso)),
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1.4f)
                    )
                    PickerChipBox(
                        label = "Saat",
                        value = DateTimeUtils.formatMinute(timeMinute),
                        onClick = { showTimePicker = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Önem Derecesi", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EventPriority.entries.forEach { p ->
                        val selected = p == priority
                        FilterChip(
                            selected = selected,
                            onClick = { priority = p },
                            label = { Text(p.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = p.color().copy(alpha = 0.22f),
                                selectedLabelColor = p.color()
                            )
                        )
                    }
                }

                Text("Kategori", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = cat == category,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cat.color().copy(alpha = 0.22f),
                                selectedLabelColor = cat.color()
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("Hatırlatma Bildirimi", style = MaterialTheme.typography.titleMedium)
                    }
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }

                if (reminderEnabled) {
                    val options = listOf(
                        0 to "Tam saatinde",
                        1 to "1 saat önce",
                        24 to "1 gün önce",
                        72 to "3 gün önce"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        options.forEach { (hrs, label) ->
                            FilterChip(
                                selected = reminderHoursBefore == hrs,
                                onClick = { reminderHoursBefore = hrs },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("İptal") }
                    Button(
                        enabled = title.trim().isNotEmpty(),
                        onClick = {
                            onSave(
                                ImportantEvent(
                                    id = initialEvent?.id ?: UUID.randomUUID().toString(),
                                    title = title.trim(),
                                    notes = notes.trim(),
                                    dateIso = dateIso,
                                    timeMinute = timeMinute,
                                    priority = priority,
                                    category = category,
                                    isDone = initialEvent?.isDone ?: false,
                                    reminderEnabled = reminderEnabled,
                                    reminderHoursBefore = reminderHoursBefore
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Kaydet")
                    }
                }
            }
        }
    }
}

@Composable
fun StudyBlockDialog(
    initialBlock: StudyBlock?,
    defaultDayOfWeek: Int,
    onDismiss: () -> Unit,
    onSaveSingle: (StudyBlock) -> Unit,
    onSaveMultipleDays: (StudyBlock, List<Int>) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    var subject by remember { mutableStateOf(initialBlock?.subject ?: "") }
    var topic by remember { mutableStateOf(initialBlock?.topic ?: "") }
    var startMinute by remember { mutableIntStateOf(initialBlock?.startMinute ?: 16 * 60) }
    var endMinute by remember { mutableIntStateOf(initialBlock?.endMinute ?: 17 * 60 + 30) }
    var colorHex by remember { mutableLongStateOf(initialBlock?.colorHex ?: StudyPalette.first()) }
    var reminderEnabled by remember { mutableStateOf(initialBlock?.reminderEnabled ?: true) }
    var reminderMinutesBefore by remember { mutableIntStateOf(initialBlock?.reminderMinutesBefore ?: 10) }

    val selectedDays = remember {
        mutableStateListOf<Int>().apply {
            add(initialBlock?.dayOfWeek ?: defaultDayOfWeek)
        }
    }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    if (showStartPicker) {
        SimpleTimePickerDialog(
            initialMinute = startMinute,
            title = "Ders Başlangıç Saati",
            onDismiss = { showStartPicker = false },
            onConfirm = { picked ->
                startMinute = picked
                if (endMinute <= picked) {
                    endMinute = (picked + 60).coerceAtMost(23 * 60 + 59)
                }
                showStartPicker = false
            }
        )
    }
    if (showEndPicker) {
        SimpleTimePickerDialog(
            initialMinute = endMinute,
            title = "Ders Bitiş Saati",
            onDismiss = { showEndPicker = false },
            onConfirm = { picked ->
                endMinute = if (picked > startMinute) picked else (startMinute + 45).coerceAtMost(23 * 60 + 59)
                showEndPicker = false
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initialBlock == null) "Ders Çalışma Bloğu Ekle" else "Ders Bloğunu Düzenle",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    if (initialBlock != null && onDelete != null) {
                        IconButton(onClick = { onDelete(initialBlock.id); onDismiss() }) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Sil",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Ders adı") },
                    placeholder = { Text("Örn: Matematik, Fizik, İngilizce") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickStudySubjects.forEach { preset ->
                        FilterChip(
                            selected = subject.equals(preset, ignoreCase = true),
                            onClick = { subject = preset },
                            label = { Text(preset) }
                        )
                    }
                }

                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Konu / Hedef (isteğe bağlı)") },
                    placeholder = { Text("Örn: Türev tekrar + 40 soru") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Text(
                    text = if (initialBlock == null) "Hangi Günler? (Birden fazla seçebilirsin)" else "Gün",
                    style = MaterialTheme.typography.labelMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    (1..7).forEach { dow ->
                        val isSelected = selectedDays.contains(dow)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) Color(colorHex)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .clickable {
                                    if (initialBlock != null) {
                                        selectedDays.clear()
                                        selectedDays.add(dow)
                                    } else {
                                        if (isSelected && selectedDays.size > 1) {
                                            selectedDays.remove(dow)
                                        } else if (!isSelected) {
                                            selectedDays.add(dow)
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = DateTimeUtils.dayNameShort(dow),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PickerChipBox(
                        label = "Başlangıç",
                        value = DateTimeUtils.formatMinute(startMinute),
                        onClick = { showStartPicker = true },
                        modifier = Modifier.weight(1f)
                    )
                    PickerChipBox(
                        label = "Bitiş",
                        value = DateTimeUtils.formatMinute(endMinute),
                        onClick = { showEndPicker = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Ders Rengi", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudyPalette.forEach { hex ->
                        val isSel = hex == colorHex
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (isSel) 2.5.dp else 0.dp,
                                    color = if (isSel) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSel) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = Color(colorHex)
                        )
                        Text("Ders Hatırlatıcısı (10 dk önce)", style = MaterialTheme.typography.titleMedium)
                    }
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("İptal") }
                    Button(
                        enabled = subject.trim().isNotEmpty() && selectedDays.isNotEmpty(),
                        onClick = {
                            val block = StudyBlock(
                                id = initialBlock?.id ?: UUID.randomUUID().toString(),
                                dayOfWeek = selectedDays.first(),
                                startMinute = startMinute,
                                endMinute = endMinute.coerceAtLeast(startMinute + 15),
                                subject = subject.trim(),
                                topic = topic.trim(),
                                colorHex = colorHex,
                                reminderEnabled = reminderEnabled,
                                reminderMinutesBefore = reminderMinutesBefore,
                                completedDates = initialBlock?.completedDates ?: emptyList()
                            )
                            if (initialBlock != null || selectedDays.size == 1) {
                                onSaveSingle(block)
                            } else {
                                onSaveMultipleDays(block, selectedDays.toList())
                            }
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Kaydet")
                    }
                }
            }
        }
    }
}

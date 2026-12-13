package com.gunplan.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.gunplan.app.data.AppData
import com.gunplan.app.data.TaskCategory
import com.gunplan.app.data.ThemeMode
import com.gunplan.app.sync.SyncConfig
import com.gunplan.app.sync.SyncDirection
import com.gunplan.app.ui.components.color
import com.gunplan.app.ui.util.DateTimeUtils
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SettingsStatsDialog(
    data: AppData,
    syncConfig: SyncConfig,
    isSyncing: Boolean,
    hasNotificationPermission: Boolean,
    onSelectTheme: (ThemeMode) -> Unit,
    onSaveSyncConfig: (token: String, gistId: String, autoSync: Boolean) -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onSyncNow: (SyncDirection) -> Unit,
    onDisconnectSync: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSendTestNotification: () -> Unit,
    onDismiss: () -> Unit
) {
    val today = LocalDate.now()
    val last7Days = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val weeklyStats = last7Days.map { date ->
        val iso = DateTimeUtils.formatIso(date)
        val tasks = data.hourlyTasks.filter { it.dateIso == iso }
        val done = tasks.count { it.isCompleted }
        val ratio = if (tasks.isEmpty()) 0f else done.toFloat() / tasks.size
        Triple(DateTimeUtils.dayNameShort(date.dayOfWeek.value), ratio, "$done/${tasks.size}")
    }

    val totalTasks = data.hourlyTasks.size
    val totalDoneTasks = data.hourlyTasks.count { it.isCompleted }
    val weeklyStudyMinutes = data.studyBlocks.sumOf { (it.endMinute - it.startMinute).coerceAtLeast(0) }

    var tokenInput by remember(syncConfig.token) { mutableStateOf(syncConfig.token) }
    var gistIdInput by remember(syncConfig.gistId) { mutableStateOf(syncConfig.gistId) }
    var autoSyncInput by remember(syncConfig.autoSync) { mutableStateOf(syncConfig.autoSync) }
    var showToken by remember { mutableStateOf(false) }

    val lastSyncFormatted = remember(syncConfig.lastSyncMillis) {
        if (syncConfig.lastSyncMillis <= 0L) "" else {
            val ldt = Instant.ofEpochMilli(syncConfig.lastSyncMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime()
            ldt.format(DateTimeFormatter.ofPattern("dd.MM HH:mm"))
        }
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
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ayarlar & Senkronizasyon",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Rounded.Close, contentDescription = "Kapat")
                    }
                }

                // Cloud Sync Card (PC + Phone via Secret GitHub Gist)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(
                            1.dp,
                            if (syncConfig.isConfigured) Color(0xFF10B981).copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            RoundedCornerShape(18.dp)
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (syncConfig.isConfigured) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
                                contentDescription = null,
                                tint = if (syncConfig.isConfigured) Color(0xFF10B981) else MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text("PC & Telefon Bulut Eşitleme", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (syncConfig.isConfigured) {
                                        if (lastSyncFormatted.isNotBlank()) "Bağlı • Son: $lastSyncFormatted" else "Bağlı (Gizli Gist)"
                                    } else {
                                        "Gizli GitHub Gist ile otomatik eşitle"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (syncConfig.isConfigured) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        }
                    }

                    Text(
                        text = "Aynı GitHub Token'ını hem PC Web arayüzüne (emnark.github.io/GunPlan) hem buraya gir; gizli yedeğin otomatik bulunup eşitlenir.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text("GitHub Token (gist yetkili)") },
                        placeholder = { Text("ghp_... veya github_pat_...") },
                        singleLine = true,
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showToken = !showToken }) {
                                Icon(
                                    imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Göster/Gizle"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = gistIdInput,
                        onValueChange = { gistIdInput = it },
                        label = { Text("Gist ID (boş bırakabilirsin, otomatik bulunur)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Otomatik eşitleme", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = autoSyncInput,
                            onCheckedChange = {
                                autoSyncInput = it
                                if (syncConfig.isConfigured) onToggleAutoSync(it)
                            }
                        )
                    }

                    Button(
                        enabled = !isSyncing && tokenInput.trim().isNotEmpty(),
                        onClick = { onSaveSyncConfig(tokenInput.trim(), gistIdInput.trim(), autoSyncInput) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (syncConfig.isConfigured) "Kaydet & Şimdi Eşitle" else "Bağlan & Eşitle")
                    }

                    if (syncConfig.isConfigured) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                enabled = !isSyncing,
                                onClick = { onSyncNow(SyncDirection.FORCE_PULL) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Buluttan Al", maxLines = 1)
                            }
                            OutlinedButton(
                                enabled = !isSyncing,
                                onClick = { onSyncNow(SyncDirection.FORCE_PUSH) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Buluta At", maxLines = 1)
                            }
                        }

                        if (syncConfig.lastSyncMessage.isNotBlank()) {
                            Text(
                                text = "Durum: ${syncConfig.lastSyncMessage}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        TextButton(
                            onClick = {
                                tokenInput = ""
                                gistIdInput = ""
                                onDisconnectSync()
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bulut Bağlantısını Kes")
                        }
                    }
                }

                // Theme selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tema Görünümü", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = data.themeMode == mode,
                                onClick = { onSelectTheme(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                }

                // 7-day bar chart
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Son 7 Gün Tamamlanma", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "$totalDoneTasks / $totalTasks görev",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        weeklyStats.forEach { (dayLabel, ratio, _) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(
                                    text = "${(ratio * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .height(66.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((66f * ratio).dp.coerceAtLeast(if (ratio > 0f) 6.dp else 0.dp))
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = dayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Text(
                        text = "Haftalık Ders Planı: ${DateTimeUtils.formatDuration(weeklyStudyMinutes)} (${data.studyBlocks.size} oturum)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                // Category breakdown
                if (data.hourlyTasks.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Kategori Dağılımı", style = MaterialTheme.typography.titleMedium)
                        TaskCategory.entries.forEach { cat ->
                            val count = data.hourlyTasks.count { it.category == cat }
                            if (count > 0) {
                                val pct = count.toFloat() / data.hourlyTasks.size
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(cat.label, style = MaterialTheme.typography.labelMedium, color = cat.color())
                                        Text("$count görev", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    LinearProgressIndicator(
                                        progress = { pct },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = cat.color(),
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                }
                            }
                        }
                    }
                }

                // Offline Backup & Restore section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Offline JSON Yedekleme", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "İstersen bulut dışında dosya olarak da tek tuşla JSON yedeği alabilir veya geri yükleyebilirsin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportBackup,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Yedek Al")
                        }
                        OutlinedButton(
                            onClick = onImportBackup,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Geri Yükle")
                        }
                    }
                }

                // Notifications section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (hasNotificationPermission) Color(0xFF10B981) else MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = if (hasNotificationPermission) "Bildirimler Aktif" else "Bildirim İzni Gerekli",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (!hasNotificationPermission) {
                        Button(
                            onClick = onRequestNotificationPermission,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Bildirim İznini Aç")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onSendTestNotification,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Test Bildirimi Gönder")
                        }
                    }
                }
            }
        }
    }
}

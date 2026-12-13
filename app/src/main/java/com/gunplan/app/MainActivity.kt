package com.gunplan.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.School
import com.gunplan.app.sync.SyncDirection
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gunplan.app.data.HourlyTask
import com.gunplan.app.data.ImportantEvent
import com.gunplan.app.data.StudyBlock
import com.gunplan.app.notifications.NotificationHelper
import com.gunplan.app.ui.dialogs.HourlyTaskDialog
import com.gunplan.app.ui.dialogs.ImportantEventDialog
import com.gunplan.app.ui.dialogs.StudyBlockDialog
import com.gunplan.app.ui.screens.DailyScheduleScreen
import com.gunplan.app.ui.screens.HomeScreen
import com.gunplan.app.ui.screens.ImportantEventsScreen
import com.gunplan.app.ui.screens.SettingsStatsDialog
import com.gunplan.app.ui.screens.StudyScheduleScreen
import com.gunplan.app.ui.theme.GunPlanTheme
import com.gunplan.app.ui.util.DateTimeUtils
import com.gunplan.app.ui.viewmodel.AppTab
import com.gunplan.app.ui.viewmodel.GunPlanViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GunPlanRoot()
        }
    }
}

@Composable
private fun GunPlanRoot(vm: GunPlanViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val appData by vm.appData.collectAsState()
    val selectedTab by vm.selectedTab.collectAsState()
    val selectedDateIso by vm.selectedDateIso.collectAsState()
    val selectedStudyDay by vm.selectedStudyDay.collectAsState()
    val syncConfig by vm.syncConfig.collectAsState()
    val isSyncing by vm.isSyncing.collectAsState()

    var hasNotifPerm by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted || NotificationHelper.hasNotificationPermission(context)
        scope.launch {
            snackbarHostState.showSnackbar(
                if (hasNotifPerm) "Bildirim izni verildi." else "Bildirim izni reddedildi."
            )
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // SAF Backup Export
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val jsonText = vm.exportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonText.toByteArray(Charsets.UTF_8))
                }
                scope.launch { snackbarHostState.showSnackbar("Yedek başarıyla kaydedildi!") }
            } catch (e: Exception) {
                scope.launch { snackbarHostState.showSnackbar("Yedek alınamadı: ${e.localizedMessage}") }
            }
        }
    }

    // SAF Backup Import
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                }
                if (raw.isNullOrBlank()) {
                    scope.launch { snackbarHostState.showSnackbar("Seçilen dosya boş.") }
                } else {
                    val result = vm.importBackupJson(raw)
                    scope.launch {
                        if (result.isSuccess) {
                            snackbarHostState.showSnackbar("Yedek başarıyla geri yüklendi!")
                        } else {
                            snackbarHostState.showSnackbar("Geçersiz yedek dosyası.")
                        }
                    }
                }
            } catch (e: Exception) {
                scope.launch { snackbarHostState.showSnackbar("Geri yükleme hatası: ${e.localizedMessage}") }
            }
        }
    }

    // Dialog states
    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<HourlyTask?>(null) }
    var defaultTaskStartMinute by remember { mutableIntStateOf(9 * 60) }

    var showEventDialog by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<ImportantEvent?>(null) }

    var showStudyDialog by remember { mutableStateOf(false) }
    var editingStudyBlock by remember { mutableStateOf<StudyBlock?>(null) }

    var showSettingsDialog by remember { mutableStateOf(false) }

    val triggerExportBackup: () -> Unit = {
        val fileName = "gunplan_yedek_${DateTimeUtils.todayIso().replace("-", "")}.json"
        exportLauncher.launch(fileName)
    }

    GunPlanTheme(themeMode = appData.themeMode) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    val navItems = listOf(
                        Triple(AppTab.HOME, "Ana Sayfa", Icons.Rounded.Home),
                        Triple(AppTab.DAILY, "Günlük", Icons.Rounded.CalendarToday),
                        Triple(AppTab.STUDY, "Ders", Icons.Rounded.School),
                        Triple(AppTab.EVENTS, "Önemli", Icons.AutoMirrored.Rounded.EventNote)
                    )
                    navItems.forEach { (tab, label, icon) ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { vm.selectTab(tab) },
                            icon = { Icon(imageVector = icon, contentDescription = label) },
                            label = { Text(label) }
                        )
                    }
                }
            },
            floatingActionButton = {
                if (selectedTab != AppTab.HOME) {
                    FloatingActionButton(
                        onClick = {
                            when (selectedTab) {
                                AppTab.DAILY -> {
                                    editingTask = null
                                    defaultTaskStartMinute = 9 * 60
                                    showTaskDialog = true
                                }
                                AppTab.STUDY -> {
                                    editingStudyBlock = null
                                    showStudyDialog = true
                                }
                                AppTab.EVENTS -> {
                                    editingEvent = null
                                    showEventDialog = true
                                }
                                AppTab.HOME -> Unit
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = "Ekle")
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    AppTab.HOME -> HomeScreen(
                        data = appData,
                        isCloudConnected = syncConfig.isConfigured,
                        isSyncing = isSyncing,
                        onSyncClick = {
                            if (!syncConfig.isConfigured) {
                                showSettingsDialog = true
                            } else {
                                vm.syncNow(SyncDirection.SMART) { _, msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            }
                        },
                        onToggleTheme = { vm.toggleDarkLight() },
                        onOpenSettings = { showSettingsDialog = true },
                        onQuickAddTask = {
                            editingTask = null
                            defaultTaskStartMinute = 9 * 60
                            showTaskDialog = true
                        },
                        onQuickAddEvent = {
                            editingEvent = null
                            showEventDialog = true
                        },
                        onQuickAddStudy = {
                            editingStudyBlock = null
                            showStudyDialog = true
                        },
                        onQuickBackup = triggerExportBackup,
                        onNavigateDaily = { vm.selectTab(AppTab.DAILY) },
                        onNavigateEvents = { vm.selectTab(AppTab.EVENTS) },
                        onNavigateStudy = { vm.selectTab(AppTab.STUDY) },
                        onToggleTask = { vm.toggleHourlyTask(it) },
                        onEditTask = { editingTask = it; showTaskDialog = true },
                        onEditEvent = { editingEvent = it; showEventDialog = true },
                        onToggleStudyBlock = { id, iso -> vm.toggleStudyBlock(id, iso) },
                        onEditStudyBlock = { editingStudyBlock = it; showStudyDialog = true }
                    )

                    AppTab.DAILY -> DailyScheduleScreen(
                        selectedDateIso = selectedDateIso,
                        allTasks = appData.hourlyTasks,
                        onSelectDate = { vm.selectDate(it) },
                        onAddTaskAtMinute = { startMin ->
                            editingTask = null
                            defaultTaskStartMinute = startMin
                            showTaskDialog = true
                        },
                        onEditTask = { editingTask = it; showTaskDialog = true },
                        onToggleTask = { vm.toggleHourlyTask(it) }
                    )

                    AppTab.STUDY -> StudyScheduleScreen(
                        selectedDayOfWeek = selectedStudyDay,
                        allStudyBlocks = appData.studyBlocks,
                        onSelectDay = { vm.selectStudyDay(it) },
                        onAddBlock = {
                            editingStudyBlock = null
                            showStudyDialog = true
                        },
                        onEditBlock = { editingStudyBlock = it; showStudyDialog = true },
                        onToggleBlock = { id, iso -> vm.toggleStudyBlock(id, iso) },
                        onCopyDay = { from, to ->
                            vm.copyStudyDay(from, to)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    "${DateTimeUtils.dayNameFull(from)} programı ${DateTimeUtils.dayNameFull(to)} gününe kopyalandı."
                                )
                            }
                        }
                    )

                    AppTab.EVENTS -> ImportantEventsScreen(
                        events = appData.importantEvents,
                        onAddEvent = {
                            editingEvent = null
                            showEventDialog = true
                        },
                        onEditEvent = { editingEvent = it; showEventDialog = true },
                        onToggleDone = { vm.toggleImportantEvent(it) }
                    )
                }
            }
        }

        if (showTaskDialog) {
            HourlyTaskDialog(
                initialTask = editingTask,
                defaultDateIso = selectedDateIso,
                defaultStartMinute = defaultTaskStartMinute,
                onDismiss = { showTaskDialog = false },
                onSave = { vm.saveHourlyTask(it) },
                onDelete = { vm.deleteHourlyTask(it) }
            )
        }

        if (showEventDialog) {
            ImportantEventDialog(
                initialEvent = editingEvent,
                onDismiss = { showEventDialog = false },
                onSave = { vm.saveImportantEvent(it) },
                onDelete = { vm.deleteImportantEvent(it) }
            )
        }

        if (showStudyDialog) {
            StudyBlockDialog(
                initialBlock = editingStudyBlock,
                defaultDayOfWeek = selectedStudyDay,
                onDismiss = { showStudyDialog = false },
                onSaveSingle = { vm.saveStudyBlock(it) },
                onSaveMultipleDays = { template, days -> vm.addStudyBlocksForDays(template, days) },
                onDelete = { vm.deleteStudyBlock(it) }
            )
        }

        if (showSettingsDialog) {
            SettingsStatsDialog(
                data = appData,
                syncConfig = syncConfig,
                isSyncing = isSyncing,
                hasNotificationPermission = hasNotifPerm,
                onSelectTheme = { vm.setThemeMode(it) },
                onSaveSyncConfig = { token, gistId, autoSync ->
                    vm.saveSyncConfigAndSync(token, gistId, autoSync) { _, msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                },
                onToggleAutoSync = { vm.updateAutoSync(it) },
                onSyncNow = { dir ->
                    vm.syncNow(dir) { _, msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                },
                onDisconnectSync = {
                    vm.disconnectCloudSync()
                    scope.launch { snackbarHostState.showSnackbar("Bulut bağlantısı kesildi.") }
                },
                onExportBackup = triggerExportBackup,
                onImportBackup = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                onRequestNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onSendTestNotification = {
                    val sent = NotificationHelper.sendTestNotification(context)
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (sent) "Test bildirimi gönderildi!" else "Önce bildirim izni vermelisin."
                        )
                    }
                },
                onDismiss = { showSettingsDialog = false }
            )
        }
    }
}

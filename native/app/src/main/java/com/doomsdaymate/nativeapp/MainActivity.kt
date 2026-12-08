package com.doomsdaymate.nativeapp

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import io.flutter.embedding.android.FlutterActivity
import com.doomsdaymate.nativeapp.diagnostics.DeviceCapabilityProbe
import com.doomsdaymate.nativeapp.diagnostics.DeviceCapabilityReport
import com.doomsdaymate.nativeapp.diagnostics.DeviceDiagnosticsScreen
import com.doomsdaymate.nativeapp.knowledge.KnowledgeDatabase
import com.doomsdaymate.nativeapp.knowledge.KnowledgeImportResult
import com.doomsdaymate.nativeapp.knowledge.KnowledgeRepository
import com.doomsdaymate.nativeapp.knowledge.KnowledgeFileImporter
import com.doomsdaymate.nativeapp.knowledge.KnowledgeSource
import com.doomsdaymate.nativeapp.knowledge.SourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import com.doomsdaymate.nativeapp.accessibility.GameAccessibilityService
import com.doomsdaymate.nativeapp.capture.ScreenCaptureService
import com.doomsdaymate.nativeapp.data.TaskCatalog
import com.doomsdaymate.nativeapp.data.AutomationCatalog
import com.doomsdaymate.nativeapp.vision.ScreenAnalyzer
import com.doomsdaymate.nativeapp.reminders.EventReminderScheduler
import com.doomsdaymate.nativeapp.overlay.DlsMateOverlayService
import com.doomsdaymate.nativeapp.events.GameActivitiesScreen
import com.doomsdaymate.nativeapp.beasts.BeastOptimizerScreen
import com.doomsdaymate.nativeapp.beasts.BeastOcrSnapshot
import com.doomsdaymate.nativeapp.beasts.BeastScreenOcrParser
import com.doomsdaymate.nativeapp.survivors.SurvivorPlannerScreen
import com.doomsdaymate.nativeapp.automation.AutomationEventLog
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class GameApp(val label: String, val packageName: String)

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    private var captureActive by mutableStateOf(false)
    private var accessibilityActive by mutableStateOf(false)
    private var overlayActive by mutableStateOf(false)
    private var overlayRunning by mutableStateOf(false)
    private var selectedTab by mutableStateOf(0)
    private var deviceReport by mutableStateOf<DeviceCapabilityReport?>(null)
    private var deviceProbeRunning by mutableStateOf(false)
    private var completedTaskIds by mutableStateOf(setOf<String>())
    private var notes by mutableStateOf(listOf<String>())
    private var recognizedText by mutableStateOf("")
    private var beastOcrSnapshot by mutableStateOf<BeastOcrSnapshot?>(null)
    private var screenState by mutableStateOf("UNKNOWN")
    private var foregroundPackage by mutableStateOf("Неизвестно")
    private var ocrReceiverRegistered = false
    private var installedGames by mutableStateOf(listOf<GameApp>())
    private var showGamePicker by mutableStateOf(false)
    private var launchMessage by mutableStateOf("Игра ещё не запущена")
    private var pendingGameLaunch: GameApp? = null
    private var moduleEnabled by mutableStateOf(mapOf<String, Boolean>())
    private var moduleIntervals by mutableStateOf(mapOf<String, String>())
    private var squadSelections by mutableStateOf(mapOf("region_resources" to 0, "zombie_hunt" to 0))
    private var activityLog by mutableStateOf(listOf<AutomationEventLog.Entry>())

    private var importMessage by mutableStateOf("Файлы ещё не импортировались.")
    private var pendingImportFormat: String = "json"
    private var pendingCsvSource: KnowledgeSource? = null
    private var pendingCsvVersion: String = ""

    private val knowledgeFileLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            importMessage = "Выбор файла отменён."
        } else {
            lifecycleScope.launch {
                importMessage = "Проверяю файл и сохраняю данные…"
                try {
                    val result = withContext(Dispatchers.IO) {
                        val repository = KnowledgeRepository(KnowledgeDatabase.get(this@MainActivity))
                        val stream = contentResolver.openInputStream(uri) ?: error("Не удалось открыть выбранный файл")
                        stream.use { input ->
                            if (pendingImportFormat == "json") {
                                repository.importJsonFile(input)
                            } else {
                                val source = pendingCsvSource ?: error("Не заданы сведения об источнике CSV")
                                repository.importCsvFile(input, source, pendingCsvVersion)
                            }
                        }
                    }
                    importMessage = when (result) {
                        is KnowledgeImportResult.Imported ->
                            "Импорт завершён. Добавлено утверждений: ${result.claimRevisions}. Пакет: ${result.batchId}. Все сведения отмечены как непроверенные."
                        KnowledgeImportResult.AlreadyImported ->
                            "Эта версия источника уже импортировалась. Повторная запись не выполнена."
                    }
                    recordActivity("Импорт базы знаний", importMessage)
                } catch (error: Exception) {
                    importMessage = "Импорт отклонён: ${error.message ?: "ошибка чтения файла"}"
                    recordActivity("Ошибка импорта базы знаний", importMessage)
                }
            }
        }
    }

    private val ocrReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ScreenCaptureService.ACTION_OCR_RESULT -> {
                    intent.getStringExtra(ScreenCaptureService.EXTRA_OCR_TEXT)?.let {
                        recognizedText = it
                        beastOcrSnapshot = BeastScreenOcrParser.parse(it)
                    }
                    intent.getStringExtra(ScreenCaptureService.EXTRA_SCREEN_STATE)?.let { nextState ->
                        if (nextState != screenState) {
                            screenState = nextState
                            recordActivity("Состояние экрана", "Распознавание: $nextState")
                        }
                    }
                }
                GameAccessibilityService.ACTION_FOREGROUND_APP -> {
                    val nextPackage = intent.getStringExtra(GameAccessibilityService.EXTRA_FOREGROUND_PACKAGE)
                        ?: "Неизвестно"
                    if (nextPackage != foregroundPackage) {
                        foregroundPackage = nextPackage
                        recordActivity("Активное приложение", nextPackage)
                    }
                }
            }
        }
    }

    private val captureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val service = Intent(this, ScreenCaptureService::class.java).apply {
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, result.data)
            }
            ContextCompat.startForegroundService(this, service)
            captureActive = true
            pendingGameLaunch?.let { app ->
                pendingGameLaunch = null
                startGameNow(app)
            }
        } else {
            captureActive = false
            pendingGameLaunch?.let { app ->
                pendingGameLaunch = null
                launchMessage = "Захват экрана не разрешён. Запускаю игру без OCR."
                startGameNow(app)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("doomsdaymate_local", MODE_PRIVATE)
        completedTaskIds = TaskCatalog.groups.flatMap { it.tasks }
            .filter { prefs.getBoolean("task_${it.id}", false) }
            .map { it.id }.toSet()
        activityLog = runCatching {
            val json = JSONArray(prefs.getString("automation_event_log", "[]"))
            List(json.length()) { index ->
                val item = json.getJSONObject(index)
                AutomationEventLog.Entry(item.optLong("time"), item.optString("title"), item.optString("detail"))
            }
        }.getOrDefault(emptyList())
        notes = runCatching {
            val json = JSONArray(prefs.getString("mate_notes", "[]"))
            List(json.length()) { index -> json.getString(index) }
        }.getOrDefault(emptyList())
        ScreenAnalyzer.initializeOpenCv()
        installedGames = findDoomsdayApps()
        moduleEnabled = AutomationCatalog.allModules.associate { module -> module.id to prefs.getBoolean("module_enabled_${module.id}", false) }
        moduleIntervals = AutomationCatalog.allModules.associate { module -> module.id to prefs.getInt("module_interval_${module.id}", module.defaultIntervalSeconds).toString() }
        squadSelections = listOf("region_resources", "zombie_hunt").associateWith { id -> prefs.getInt("squad_$id", 0).coerceIn(0, 5) }

        setContent {
            var expandedGroupId by remember { mutableStateOf(TaskCatalog.groups.first().id) }
            var activitySubTab by remember { mutableStateOf(0) }
            var noteDraft by remember { mutableStateOf("") }
            val resetTasks = {
                val editor = prefs.edit()
                TaskCatalog.groups.flatMap { it.tasks }.forEach { editor.putBoolean("task_${it.id}", false) }
                editor.apply()
                completedTaskIds = emptySet()
            }

            MaterialTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            navigationIcon = {
                                IconButton(onClick = { enableDlsMateOverlay() }) {
                                    androidx.compose.material3.Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = if (overlayRunning) "DLSMate запущен" else "Включить DLSMate",
                                        tint = if (overlayRunning && overlayActive && accessibilityActive) Color(0xFF16834A) else Color(0xFFB3261E)
                                    )
                                }
                            },
                            title = { Text("DoomsdayMate") },
                            actions = {
                                TextButton(onClick = {
                                    startActivity(
                                        FlutterActivity.withCachedEngine(DlsMateApplication.FLUTTER_ENGINE_ID)
                                            .build(this@MainActivity)
                                    )
                                }) { Text("Flutter") }
                                if (selectedTab == 1 && activitySubTab == 0) {
                                    TextButton(onClick = resetTasks) { Text("Сброс") }
                                }
                            }
                        )
                    },
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                icon = { androidx.compose.material3.Icon(Icons.Default.Dashboard, contentDescription = null) },
                                label = { Text("Обзор") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                icon = { androidx.compose.material3.Icon(Icons.Default.Checklist, contentDescription = null) },
                                label = { Text("Активности") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                icon = { androidx.compose.material3.Icon(Icons.Default.Notes, contentDescription = null) },
                                label = { Text("Заметки") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 3,
                                onClick = { selectedTab = 3 },
                                icon = { androidx.compose.material3.Icon(Icons.Default.Checklist, contentDescription = null) },
                                label = { Text("Модули") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 4,
                                onClick = { selectedTab = 4 },
                                icon = { androidx.compose.material3.Icon(Icons.Default.Info, contentDescription = null) },
                                label = { Text("Журнал") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 6,
                                onClick = { selectedTab = 6 },
                                icon = { androidx.compose.material3.Icon(Icons.Default.Info, contentDescription = null) },
                                label = { Text("Устройство") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 5,
                                onClick = { selectedTab = 5 },
                                icon = { androidx.compose.material3.Icon(Icons.Default.Info, contentDescription = null) },
                                label = { Text("О приложении") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 7,
                                onClick = { selectedTab = 7 },
                                icon = { androidx.compose.material3.Icon(Icons.Default.Checklist, contentDescription = null) },
                                label = { Text("Звери") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 8,
                                onClick = { selectedTab = 8 },
                                icon = { androidx.compose.material3.Icon(Icons.Default.Checklist, contentDescription = null) },
                                label = { Text("Выжившие") }
                            )
                        }
                    },
                    containerColor = Color(0xFFF5F7FC)
                ) { padding ->
                    Column(Modifier.fillMaxSize().padding(padding)) {
                        SetupStatusBanner(
                            overlayPermissionGranted = overlayActive,
                            accessibilityGranted = accessibilityActive,
                            onOverlayPermission = {
                                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                            },
                            onAccessibilityPermission = {
                                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            }
                        )
                        when (selectedTab) {
                            0 -> DashboardScreen(
                                completed = completedTaskIds.size,
                                completedTaskIds = completedTaskIds,
                                onOpenTasks = { selectedTab = 1 },
                                onOpenGroup = { groupId ->
                                    expandedGroupId = groupId
                                    selectedTab = 1
                                },
                                captureActive = captureActive,
                                accessibilityActive = accessibilityActive,
                                recognizedText = recognizedText,
                                screenState = screenState,
                                foregroundPackage = foregroundPackage,
                                installedGames = installedGames,
                                showGamePicker = showGamePicker,
                                launchMessage = launchMessage,
                                onChooseGame = { app -> launchGame(app) },
                                onOpenGamePicker = { installedGames = findDoomsdayApps(); showGamePicker = true },
                                onDismissGamePicker = { showGamePicker = false },
                                onCapture = {
                                    val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                                    captureLauncher.launch(manager.createScreenCaptureIntent())
                                },
                                onAccessibility = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                                overlayActive = overlayActive,
                                onEnableOverlay = { enableDlsMateOverlay() }
                            )
                            1 -> Column(Modifier.fillMaxSize()) {
                                TabRow(selectedTabIndex = activitySubTab) {
                                    Tab(
                                        selected = activitySubTab == 0,
                                        onClick = { activitySubTab = 0 },
                                        text = { Text("Задачи") }
                                    )
                                    Tab(
                                        selected = activitySubTab == 1,
                                        onClick = { activitySubTab = 1 },
                                        text = { Text("Ивенты") }
                                    )
                                }
                                when (activitySubTab) {
                                    0 -> ChecklistScreen(
                                        expandedGroupId = expandedGroupId,
                                        completedTaskIds = completedTaskIds,
                                        onExpand = { expandedGroupId = it },
                                        onToggle = { id, checked ->
                                            completedTaskIds = if (checked) completedTaskIds + id else completedTaskIds - id
                                            prefs.edit().putBoolean("task_$id", checked).apply()
                                        },
                                        onReset = resetTasks
                                    )
                                    else -> GameActivitiesScreen()
                                }
                            }
                            2 -> NotesScreen(
                                draft = noteDraft,
                                notes = notes,
                                onDraftChange = { noteDraft = it },
                                onAdd = {
                                    val value = noteDraft.trim()
                                    if (value.isNotEmpty()) {
                                        notes = listOf(value) + notes
                                        noteDraft = ""
                                        prefs.edit().putString("mate_notes", JSONArray(notes).toString()).apply()
                                    }
                                },
                                onRemove = { index ->
                                    notes = notes.filterIndexed { i, _ -> i != index }
                                    prefs.edit().putString("mate_notes", JSONArray(notes).toString()).apply()
                                }
                            )
                            3 -> AutomationSettingsScreen(
                                enabled = moduleEnabled,
                                intervals = moduleIntervals,
                                squadSelections = squadSelections,
                                onSquadChange = { id, squad ->
                                    squadSelections = squadSelections + (id to squad)
                                    prefs.edit().putInt("squad_$id", squad).apply()
                                },
                                onEnabledChange = { id, value ->
                                    moduleEnabled = moduleEnabled + (id to value)
                                    prefs.edit().putBoolean("module_enabled_$id", value).apply()
                                },
                                onIntervalChange = { id, value ->
                                    moduleIntervals = moduleIntervals + (id to value)
                                    value.toIntOrNull()?.takeIf { it in 1..86400 }?.let { seconds ->
                                        prefs.edit().putInt("module_interval_$id", seconds).apply()
                                    }
                                }
                            )
                            4 -> ActivityLogScreen(
                                entries = activityLog,
                                onClear = {
                                    activityLog = emptyList()
                                    prefs.edit().remove("automation_event_log").apply()
                                }
                            )
                            7 -> BeastOptimizerScreen(
                                ocrSnapshot = beastOcrSnapshot,
                                onApplyOcr = { snapshot ->
                                    recordActivity(
                                        "Данные зверя распознаны",
                                        "Предварительные поля применены вручную; требуется сверка с игровым экраном."
                                    )
                                    beastOcrSnapshot = snapshot
                                }
                            )
                            8 -> SurvivorPlannerScreen()
                            5 -> AboutScreen(
                                importMessage = importMessage,
                                onPickJson = {
                                    pendingImportFormat = "json"
                                    pendingCsvSource = null
                                    knowledgeFileLauncher.launch(arrayOf("application/json"))
                                },
                                onPickCsv = { source, version ->
                                    pendingImportFormat = "csv"
                                    pendingCsvSource = source
                                    pendingCsvVersion = version
                                    knowledgeFileLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain"))
                                }
                            )
                            else -> DeviceDiagnosticsScreen(
                                report = deviceReport,
                                running = deviceProbeRunning,
                                onInspect = { inspectDeviceCapabilities() }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun inspectDeviceCapabilities() {
        if (deviceProbeRunning) return
        deviceProbeRunning = true
        lifecycleScope.launch {
            try {
                deviceReport = DeviceCapabilityProbe.inspect(this@MainActivity)
                deviceReport?.let { recordActivity("Диагностика устройства", it.summary()) }
            } finally {
                deviceProbeRunning = false
            }
        }
    }

    private fun recordActivity(title: String, detail: String) {
        activityLog = AutomationEventLog.append(activityLog, title, detail, System.currentTimeMillis())
        val json = JSONArray()
        activityLog.forEach { entry ->
            json.put(JSONObject().put("time", entry.timestampMs).put("title", entry.title).put("detail", entry.detail))
        }
        getSharedPreferences("doomsdaymate_local", MODE_PRIVATE)
            .edit().putString("automation_event_log", json.toString()).apply()
    }

    private fun findDoomsdayApps(): List<GameApp> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { info ->
                val label = info.loadLabel(packageManager)?.toString().orEmpty()
                val packageName = info.activityInfo?.packageName.orEmpty()
                if (packageName.isBlank() || !label.contains("doomsday", ignoreCase = true)) null
                else GameApp(label, packageName)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun launchGame(app: GameApp) {
        showGamePicker = false
        pendingGameLaunch = app

        // Bring up the floating helper before leaving the app.
        if (Settings.canDrawOverlays(this) && accessibilityActive) {
            runCatching {
                startService(Intent(this, DlsMateOverlayService::class.java))
                overlayRunning = true
                overlayActive = true
            }.onFailure {
                launchMessage = "Не удалось включить плавающего помощника: ${it.localizedMessage}"
            }
        } else {
            launchMessage = "Для плавающего помощника нужны разрешения «Поверх других приложений» и «Специальные возможности»."
        }

        // MediaProjection consent must be shown while this Activity is visible.
        if (!captureActive) {
            launchMessage = "Сначала разреши захват экрана Android — затем автоматически открою игру."
            val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            captureLauncher.launch(manager.createScreenCaptureIntent())
            return
        }
        startGameNow(app)
    }

    private fun startGameNow(app: GameApp) {
        val launchIntent = packageManager.getLaunchIntentForPackage(app.packageName)
        if (launchIntent == null) {
            launchMessage = "Не удалось открыть ${app.label}"
            return
        }
        launchMessage = "Запускаю ${app.label}. DLSMate остаётся работать поверх игры."
        runCatching { startActivity(launchIntent) }
            .onFailure { launchMessage = "Ошибка запуска: ${it.localizedMessage ?: "неизвестная ошибка"}" }
    }

    override fun onStart() {
        super.onStart()
        if (!ocrReceiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                ocrReceiver,
                IntentFilter().apply {
                    addAction(ScreenCaptureService.ACTION_OCR_RESULT)
                    addAction(GameAccessibilityService.ACTION_FOREGROUND_APP)
                },
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            ocrReceiverRegistered = true
        }
    }

    override fun onStop() {
        if (ocrReceiverRegistered) {
            unregisterReceiver(ocrReceiver)
            ocrReceiverRegistered = false
        }
        super.onStop()
    }

    private fun enableDlsMateOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        if (!accessibilityActive) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            return
        }
        runCatching {
            startService(Intent(this, DlsMateOverlayService::class.java))
            overlayRunning = true
            overlayActive = true
            recordActivity("DLSMate", "Плавающая кнопка запущена")
        }.onFailure {
            recordActivity("Ошибка DLSMate", it.localizedMessage ?: "Не удалось запустить плавающую кнопку")
        }
    }

    override fun onResume() {
        super.onResume()
        overlayActive = Settings.canDrawOverlays(this)
        overlayRunning = getSharedPreferences("doomsdaymate_overlay", MODE_PRIVATE)
            .getBoolean("running", false)
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).orEmpty()
        val component = ComponentName(this, GameAccessibilityService::class.java).flattenToString()
        accessibilityActive = enabled.split(':').any { it.equals(component, ignoreCase = true) }
    }
}

@Composable
private fun SetupStatusBanner(
    overlayPermissionGranted: Boolean,
    accessibilityGranted: Boolean,
    onOverlayPermission: () -> Unit,
    onAccessibilityPermission: () -> Unit
) {
    val missing = buildList {
        if (!overlayPermissionGranted) add("Поверх других приложений")
        if (!accessibilityGranted) add("Специальные возможности")
    }
    if (missing.isEmpty()) return
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE8E8))
    ) {
        Column(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("DLSMate не активирован полностью", color = Color(0xFFB3261E), style = MaterialTheme.typography.titleSmall)
            Text("Необходимо включить разрешения:", color = Color(0xFF7A2520), style = MaterialTheme.typography.bodySmall)
            if (!overlayPermissionGranted) {
                TextButton(onClick = onOverlayPermission) {
                    Text("● Разрешить показ поверх игры", color = Color(0xFFB3261E))
                }
            }
            if (!accessibilityGranted) {
                TextButton(onClick = onAccessibilityPermission) {
                    Text("● Включить специальные возможности", color = Color(0xFFB3261E))
                }
            }
        }
    }
}

@Composable
private fun DashboardScreen(
    completed: Int,
    completedTaskIds: Set<String>,
    onOpenTasks: () -> Unit,
    onOpenGroup: (String) -> Unit,
    captureActive: Boolean,
    accessibilityActive: Boolean,
    recognizedText: String,
    screenState: String,
    foregroundPackage: String,
    installedGames: List<GameApp>,
    showGamePicker: Boolean,
    launchMessage: String,
    onChooseGame: (GameApp) -> Unit,
    onOpenGamePicker: () -> Unit,
    onDismissGamePicker: () -> Unit,
    onCapture: () -> Unit,
    onAccessibility: () -> Unit,
    overlayActive: Boolean,
    onEnableOverlay: () -> Unit
) {
    val total = TaskCatalog.totalTasks
    val progress = if (total == 0) 0f else completed.toFloat() / total
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF18243A)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(22.dp)) {
                Text("КОМАНДНЫЙ ЦЕНТР", color = Color(0xFF9FC5FF), style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                Text("Командир, всё под контролем", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(14.dp))
                Text("$completed / $total задач выполнено", color = Color.White)
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF7FE1C3)
                )
            }
        }
        Text("Подключение к игре", style = MaterialTheme.typography.titleLarge)
        Text(launchMessage, color = Color.Gray, style = MaterialTheme.typography.bodySmall)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                val screenDescription = when (screenState) {
                    "LOADING" -> "Игра загружается"
                    "HOME_CANDIDATE" -> "Похоже на главный экран — это ещё не разрешение на нажатия"
                    else -> "Экран не подтверждён — автоматические действия остановлены"
                }
                Text("Диагностика экрана", style = MaterialTheme.typography.titleMedium)
                Text(screenDescription, color = if (screenState == "HOME_CANDIDATE") Color(0xFF946200) else Color.Gray)
                Text("Захват экрана: ${if (captureActive) "включён" else "выключен"}")
                if (captureActive) {
                    Text("Захват активен. Перейдите в игру — OCR будет анализировать видимый экран.")
                } else {
                    Button(onClick = onCapture, modifier = Modifier.fillMaxWidth()) {
                        Text("Разрешить захват экрана для OCR")
                    }
                    Text(
                        "Android покажет системный запрос на запись/трансляцию экрана. Подтвердите его, затем вернитесь в игру.",
                        color = Color.Gray,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text("Активное приложение: $foregroundPackage", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                Text("OCR — только подсказка. Сам по себе он не разрешает управление игрой.",
                    color = Color.Gray, style = MaterialTheme.typography.bodySmall)
            }
        }
        Button(onClick = onOpenGamePicker, modifier = Modifier.fillMaxWidth()) {
            Text("Запустить Doomsday")
        }
        if (showGamePicker) {
            AlertDialog(
                onDismissRequest = onDismissGamePicker,
                title = { Text("Выбрать версию игры") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (installedGames.isEmpty()) {
                            Text("Не нашёл установленную игру с названием Doomsday. Проверь, что игра установлена.")
                        } else {
                            installedGames.forEach { app ->
                                OutlinedButton(
                                    onClick = { onChooseGame(app) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(app.label)
                                        Text(app.packageName, color = Color.Gray, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = onDismissGamePicker) { Text("Закрыть") }
                }
            )
        }

        StatusCard("Специальные возможности", "Разрешение Android для управления касаниями", accessibilityActive)
        OutlinedButton(onClick = onAccessibility, modifier = Modifier.fillMaxWidth()) {
            Text(if (accessibilityActive) "Настроить специальные возможности" else "Включить специальные возможности")
        }
        Text("Плавающий помощник DLSMate", style = MaterialTheme.typography.titleMedium)
        Button(onClick = onEnableOverlay, modifier = Modifier.fillMaxWidth()) {
            Text(if (overlayActive) "Показать кнопку DLSMate" else "Включить кнопку DLSMate поверх игры")
        }
        Text("После разрешения Android появится перетаскиваемая синяя кнопка робота поверх игры.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
        Text(
            "После включения вернись сюда. Список игровых задач находится ниже.",
            color = Color.Gray,
            style = MaterialTheme.typography.bodySmall
        )
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Игровые направления", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onOpenTasks) { Text("Все задачи") }
        }
        TaskCatalog.groups.forEach { group ->
            val done = group.tasks.count { it.id in completedTaskIds }
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onOpenGroup(group.id) }
            ) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(group.title, style = MaterialTheme.typography.titleMedium)
                        Text("${group.tasks.size} пунктов", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("›", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF6545D8))
                }
            }
        }
        Text(
            "Отметки и заметки сохраняются на телефоне. Для автоматических действий нужны отдельное разрешение и подтверждение.",
            color = Color(0xFF596579),
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun ChecklistScreen(
    expandedGroupId: String,
    completedTaskIds: Set<String>,
    onExpand: (String) -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onReset: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Контроль игры", style = MaterialTheme.typography.headlineSmall)
        Text("Все шесть направлений из предыдущей версии сохранены. Отметки хранятся локально.", color = Color.Gray)
        TaskCatalog.groups.forEach { group ->
            val expanded = expandedGroupId == group.id
            val done = group.tasks.count { it.id in completedTaskIds }
            Card(Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        Modifier.fillMaxWidth().clickable { onExpand(if (expanded) "" else group.id) }.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(group.title, style = MaterialTheme.typography.titleMedium)
                            Text("$done / ${group.tasks.size} выполнено", color = Color.Gray)
                        }
                        Text(if (expanded) "−" else "+", style = MaterialTheme.typography.titleLarge)
                    }
                    if (expanded) {
                        group.tasks.forEach { task ->
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(
                                    checked = task.id in completedTaskIds,
                                    onCheckedChange = { onToggle(task.id, it) }
                                )
                                Column(Modifier.padding(top = 10.dp).weight(1f)) {
                                    Text(task.title, style = MaterialTheme.typography.bodyLarge)
                                    Text(task.detail, color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
        OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth()) {
            Text("Сбросить все отметки")
        }
    }
}

@Composable
private fun NotesScreen(
    draft: String,
    notes: List<String>,
    onDraftChange: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Заметки командира", style = MaterialTheme.typography.headlineSmall)
        Text("Координаты, время ралли, цели и договорённости альянса.", color = Color.Gray)
        OutlinedTextField(
            value = draft,
            onValueChange = onDraftChange,
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            label = { Text("Новая заметка") }
        )
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("Добавить заметку") }
        if (notes.isEmpty()) Text("Пока заметок нет. Добавь первую запись.", color = Color.Gray)
        notes.forEachIndexed { index, note ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(note, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onRemove(index) }) { Text("Удалить") }
                }
            }
        }
    }
}


@Composable
private fun AutomationSettingsScreen(
    enabled: Map<String, Boolean>,
    intervals: Map<String, String>,
    squadSelections: Map<String, Int>,
    onSquadChange: (String, Int) -> Unit,
    onEnabledChange: (String, Boolean) -> Unit,
    onIntervalChange: (String, String) -> Unit
) {
    val context = LocalContext.current
    val reminderPrefs = remember { context.getSharedPreferences("doomsdaymate_local", Context.MODE_PRIVATE) }
    var reminderTimes by remember {
        mutableStateOf(
            AutomationCatalog.events.mapNotNull { event ->
                val time = reminderPrefs.getLong("event_reminder_at_${event.id}", 0L)
                if (time > System.currentTimeMillis()) event.id to time else null
            }.toMap()
        )
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Модули автоматизации", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Настройки перенесены по образцу DLSBotAndroid. Интервалы указаны в секундах. Переключатели пока сохраняют предпочтения, но не запускают игровые действия.",
            color = Color.Gray,
            style = MaterialTheme.typography.bodySmall
        )
        Text("Основные модули", style = MaterialTheme.typography.titleLarge)
        AutomationCatalog.modules.forEach { module ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(module.title, style = MaterialTheme.typography.titleMedium)
                            Text(module.description, color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = enabled[module.id] ?: false,
                            onCheckedChange = { onEnabledChange(module.id, it) }
                        )
                    }
                    OutlinedTextField(
                        value = intervals[module.id] ?: module.defaultIntervalSeconds.toString(),
                        onValueChange = { input ->
                            if (input.length <= 5 && input.all(Char::isDigit)) onIntervalChange(module.id, input)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Интервал, секунд") },
                        supportingText = { Text("Допустимо от 1 до 86400 секунд") },
                        singleLine = true
                    )
                    if (module.id == "region_resources" || module.id == "zombie_hunt") {
                        Text("Отряд для отправки", style = MaterialTheme.typography.labelLarge)
                        Text("0 — автоматический выбор игры. При ручном выборе занятому отряду не мешаем.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (0..5).forEach { squad ->
                                if (squadSelections[module.id] == squad) {
                                    Button(onClick = { onSquadChange(module.id, squad) }) { Text(squad.toString()) }
                                } else {
                                    OutlinedButton(onClick = { onSquadChange(module.id, squad) }) { Text(squad.toString()) }
                                }
                            }
                        }
                    }
                }
            }
        }
        Text("Ивенты — каждый отдельно", style = MaterialTheme.typography.titleLarge)
        Text(
            "Каждый ивент имеет собственный переключатель и интервал проверки. Интервал не означает длительность самого события.",
            color = Color.Gray,
            style = MaterialTheme.typography.bodySmall
        )
        AutomationCatalog.events.forEach { module ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(module.title, style = MaterialTheme.typography.titleMedium)
                            Text(module.description, color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = enabled[module.id] ?: false,
                            onCheckedChange = { onEnabledChange(module.id, it) }
                        )
                    }
                    OutlinedTextField(
                        value = intervals[module.id] ?: module.defaultIntervalSeconds.toString(),
                        onValueChange = { input ->
                            if (input.length <= 5 && input.all(Char::isDigit)) onIntervalChange(module.id, input)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Интервал проверки, секунд") },
                        supportingText = { Text("Допустимо от 1 до 86400 секунд") },
                        singleLine = true
                    )
                    val reminderAt = reminderTimes[module.id]
                    if (reminderAt != null) {
                        Text(
                            "Запланировано: " + EventReminderScheduler.formattedTime(reminderAt),
                            color = Color(0xFF16834A),
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Text("Напоминание не запланировано", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val time = EventReminderScheduler.schedule(context, module.id, module.title, 30)
                                reminderTimes = reminderTimes + (module.id to time)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Через 30 мин") }
                        OutlinedButton(
                            onClick = {
                                val time = EventReminderScheduler.schedule(context, module.id, module.title, 60)
                                reminderTimes = reminderTimes + (module.id to time)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Через 1 час") }
                    }
                    TextButton(
                        onClick = {
                            EventReminderScheduler.cancel(context, module.id)
                            reminderTimes = reminderTimes - module.id
                        }
                    ) { Text("Отменить напоминание") }
                }
            }
        }
    }
}

@Composable
private fun ActivityLogScreen(
    entries: List<AutomationEventLog.Entry>,
    onClear: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("dd.MM HH:mm:ss", Locale.getDefault()) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text("Журнал действий", style = MaterialTheme.typography.headlineSmall)
                Text("Локальная история распознавания и отметок. Это журнал событий, а не подтверждение выполнения игровых действий.",
                    color = Color.Gray, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onClear, enabled = entries.isNotEmpty()) { Text("Очистить") }
        }
        Text("Записей: ${entries.size} / ${AutomationEventLog.MAX_ENTRIES}", color = Color.Gray)
        if (entries.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Text("Пока событий нет. Здесь появятся изменения состояния экрана, переключения активного приложения и отметки задач.",
                    Modifier.padding(16.dp))
            }
        } else {
            entries.forEach { entry ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(entry.title, style = MaterialTheme.typography.titleMedium)
                        if (entry.detail.isNotBlank()) Text(entry.detail, style = MaterialTheme.typography.bodyMedium)
                        Text(formatter.format(Date(entry.timestampMs)), color = Color.Gray, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutScreen(
    importMessage: String,
    onPickJson: () -> Unit,
    onPickCsv: (KnowledgeSource, String) -> Unit
) {
    var showCsvDialog by remember { mutableStateOf(false) }
    var sourceTitle by remember { mutableStateOf("") }
    var sourceUrl by remember { mutableStateOf("") }
    var publisher by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("ru") }
    var evidenceGroup by remember { mutableStateOf("") }
    var sourceVersion by remember { mutableStateOf("1") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("DoomsdayMate", style = MaterialTheme.typography.headlineMedium)
        Text("Нативный Android-помощник командира. Основные данные и отметки хранятся локально.")
        StatusCard("Захват экрана", "MediaProjection с системным подтверждением", false)
        StatusCard("Распознавание", "OpenCV + ML Kit OCR", false)
        StatusCard("Касания", "AccessibilityService с разрешением Android", false)

        Text("База знаний", style = MaterialTheme.typography.titleLarge)
        Text("Импортируйте подготовленный JSON или CSV. Файл читается локально, данные проходят проверку и сохраняются в SQLite. Импорт не подтверждает достоверность сведений и не подключается к игровому управлению.",
            color = Color.Gray, style = MaterialTheme.typography.bodySmall)
        Button(onClick = onPickJson, modifier = Modifier.fillMaxWidth()) {
            Text("Выбрать JSON-файл")
        }
        OutlinedButton(onClick = { showCsvDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Выбрать CSV-файл")
        }
        Card(Modifier.fillMaxWidth()) {
            Text(importMessage, Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
        }

        Text("Автоматическое выполнение игровых сценариев пока не включено. Сначала необходимо проверить распознавание экранов и безопасные условия каждого действия.")
    }

    if (showCsvDialog) {
        AlertDialog(
            onDismissRequest = { showCsvDialog = false },
            title = { Text("Источник для CSV") },
            text = {
                Column(
                    Modifier.height(420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("CSV не содержит метаданные источника, поэтому укажите их перед импортом.")
                    OutlinedTextField(sourceTitle, { sourceTitle = it }, label = { Text("Название источника") }, singleLine = true)
                    OutlinedTextField(sourceUrl, { sourceUrl = it }, label = { Text("HTTPS-ссылка") }, singleLine = true)
                    OutlinedTextField(publisher, { publisher = it }, label = { Text("Издатель") }, singleLine = true)
                    OutlinedTextField(language, { language = it }, label = { Text("Язык (например, ru)") }, singleLine = true)
                    OutlinedTextField(evidenceGroup, { evidenceGroup = it }, label = { Text("Группа доказательств") }, singleLine = true)
                    OutlinedTextField(sourceVersion, { sourceVersion = it }, label = { Text("Версия источника") }, singleLine = true)
                    Text("Принимаются только HTTPS-ссылки. Все записи после импорта будут непроверенными.",
                        color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = sourceTitle.isNotBlank() && sourceUrl.startsWith("https://") &&
                        publisher.isNotBlank() && language.isNotBlank() && evidenceGroup.isNotBlank() &&
                        sourceVersion.isNotBlank(),
                    onClick = {
                        val source = KnowledgeSource(
                            id = KnowledgeFileImporter.csvSourceIdFor(sourceUrl.trim(), publisher.trim()),
                            title = sourceTitle.trim(),
                            url = sourceUrl.trim(),
                            publisher = publisher.trim(),
                            language = language.trim(),
                            sourceType = SourceType.OTHER,
                            publishedAt = null,
                            accessedAt = Instant.now(),
                            evidenceGroup = evidenceGroup.trim()
                        )
                        showCsvDialog = false
                        onPickCsv(source, sourceVersion.trim())
                    }
                ) { Text("Продолжить") }
            },
            dismissButton = {
                TextButton(onClick = { showCsvDialog = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun StatusCard(title: String, subtitle: String, active: Boolean) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Text(if (active) "ВКЛ." else "НЕ ВКЛ.", color = if (active) Color(0xFF16834A) else Color(0xFF8A6470))
        }
    }
}

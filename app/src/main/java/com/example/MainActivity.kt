package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.entity.IntervalPresetEntity
import com.example.data.entity.RepeatAlarmEntity
import com.example.model.ActiveSessionType
import com.example.model.formatDurationMillis
import com.example.ui.PulseTimerViewModel
import com.example.ui.components.IntervalEditorSheet
import com.example.ui.components.RepeatAlarmEditorSheet
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.IntervalsScreen
import com.example.ui.screens.QuickTimerScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PulseTimerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: PulseTimerViewModel by viewModels {
        val app = application as PulseTimerApp
        PulseTimerViewModel.Factory(
            repository = app.repository,
            timerEngine = app.timerEngine,
            soundEngine = app.soundEngine,
            alarmScheduler = app.alarmScheduler,
            notificationHelper = app.notificationHelper
        )
    }

    private var requestedTabState = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntentTab(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val activeTimer by viewModel.activeTimer.collectAsStateWithLifecycle()
            val isDark = when (settings.themeMode) {
                AppThemeMode.HOLO_DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            // Update system status/navigation bar icon polarity dynamically for Holo Dark vs Light
            LaunchedEffect(isDark) {
                val transparent = Color.Transparent.toArgb()
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(transparent)
                    } else {
                        SystemBarStyle.light(transparent, transparent)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(transparent)
                    } else {
                        SystemBarStyle.light(transparent, transparent)
                    }
                )
            }

            // Keep screen awake during active workouts when enabled in settings
            DisposableEffect(activeTimer.isRunning, settings.keepScreenOn) {
                if (activeTimer.isRunning && settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            PulseTimerTheme(themeMode = settings.themeMode) {
                PulseTimerRoot(
                    viewModel = viewModel,
                    initialTab = requestedTabState.intValue,
                    onConsumeTab = { requestedTabState.intValue = it }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntentTab(intent)
    }

    private fun handleIntentTab(intent: Intent?) {
        val tab = intent?.getIntExtra(EXTRA_OPEN_TAB, -1) ?: -1
        if (tab in 0..2) {
            requestedTabState.intValue = tab
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }
}

private data class NavTab(
    val index: Int,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_TABS = listOf(
    NavTab(0, "Intervals", Icons.Rounded.FitnessCenter, Icons.Outlined.FitnessCenter, "tab_intervals"),
    NavTab(1, "Alarms", Icons.Rounded.Alarm, Icons.Outlined.Alarm, "tab_alarms"),
    NavTab(2, "Quick", Icons.Rounded.Timer, Icons.Outlined.Timer, "tab_quick")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PulseTimerRoot(
    viewModel: PulseTimerViewModel,
    initialTab: Int,
    onConsumeTab: (Int) -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val intervalPresets by viewModel.intervalPresets.collectAsStateWithLifecycle()
    val selectedIntervalId by viewModel.selectedIntervalId.collectAsStateWithLifecycle()
    val repeatAlarms by viewModel.repeatAlarms.collectAsStateWithLifecycle()
    val quickPresets by viewModel.quickTimerPresets.collectAsStateWithLifecycle()
    val activeTimer by viewModel.activeTimer.collectAsStateWithLifecycle()

    var currentTab by remember { mutableIntStateOf(initialTab) }
    LaunchedEffect(initialTab) {
        currentTab = initialTab
    }

    var showSettings by remember { mutableStateOf(false) }
    var editingInterval by remember { mutableStateOf<IntervalPresetEntity?>(null) }
    var showIntervalEditor by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<RepeatAlarmEntity?>(null) }
    var showAlarmEditor by remember { mutableStateOf(false) }

    // Request POST_NOTIFICATIONS once on Android 13+ so background timer notifications appear reliably
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Back button returns to Intervals home tab from secondary tabs
    if (currentTab != 0) {
        BackHandler {
            currentTab = 0
            onConsumeTab(0)
        }
    }

    val themeIcon = when (settings.themeMode) {
        AppThemeMode.HOLO_DARK -> Icons.Rounded.DarkMode
        AppThemeMode.LIGHT -> Icons.Rounded.LightMode
        AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
    }

    val showActivePill = activeTimer.isRunning && (
        (activeTimer.sessionType == ActiveSessionType.INTERVAL && currentTab != 0) ||
            (activeTimer.sessionType == ActiveSessionType.QUICK_TIMER && currentTab != 2)
        )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    NAV_TABS.forEach { tab ->
                        val selected = currentTab == tab.index
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                currentTab = tab.index
                                onConsumeTab(tab.index)
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "PulseTimer",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                AnimatedVisibility(visible = showActivePill) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.clickable {
                                            val target = if (activeTimer.sessionType == ActiveSessionType.INTERVAL) 0 else 2
                                            currentTab = target
                                            onConsumeTab(target)
                                        }
                                    ) {
                                        Text(
                                            text = formatDurationMillis(activeTimer.remainingMillis),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.cycleThemeMode() },
                                modifier = Modifier.testTag("theme_toggle_button")
                            ) {
                                Icon(
                                    imageVector = themeIcon,
                                    contentDescription = "Theme: ${settings.themeMode.label}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { showSettings = true },
                                modifier = Modifier.testTag("settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Settings",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            NAV_TABS.forEach { tab ->
                                val selected = currentTab == tab.index
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        currentTab = tab.index
                                        onConsumeTab(tab.index)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    when (currentTab) {
                        0 -> ExtendedFloatingActionButton(
                            onClick = {
                                editingInterval = null
                                showIntervalEditor = true
                            },
                            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            text = { Text("New Workout") },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_new_interval")
                        )
                        1 -> ExtendedFloatingActionButton(
                            onClick = {
                                editingAlarm = null
                                showAlarmEditor = true
                            },
                            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            text = { Text("New Alarm") },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_new_alarm")
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentTab) {
                        0 -> IntervalsScreen(
                            presets = intervalPresets,
                            selectedPresetId = selectedIntervalId,
                            activeTimer = activeTimer,
                            defaultSound = settings.defaultSound,
                            defaultCustomUri = settings.defaultCustomSoundUri,
                            defaultCustomTitle = settings.defaultCustomSoundTitle,
                            onSelectPreset = viewModel::selectInterval,
                            onStartPreset = viewModel::startInterval,
                            onSaveQuickWorkout = viewModel::saveIntervalPreset,
                            onPause = viewModel::pauseTimer,
                            onResume = viewModel::resumeTimer,
                            onSkip = viewModel::skipStep,
                            onReset = viewModel::resetTimer,
                            onStop = viewModel::stopTimer,
                            onEditPreset = {
                                editingInterval = it
                                showIntervalEditor = true
                            },
                            onDeletePreset = viewModel::deleteIntervalPreset,
                            onPreviewSound = { id, uri -> viewModel.previewSound(id, uri) }
                        )

                        1 -> AlarmsScreen(
                            alarms = repeatAlarms,
                            onToggleAlarm = viewModel::toggleRepeatAlarm,
                            onEditAlarm = {
                                editingAlarm = it
                                showAlarmEditor = true
                            },
                            onDeleteAlarm = viewModel::deleteRepeatAlarm,
                            onPreviewSound = { id, uri -> viewModel.previewSound(id, uri) }
                        )

                        2 -> QuickTimerScreen(
                            quickPresets = quickPresets,
                            activeTimer = activeTimer,
                            defaultSound = settings.defaultSound,
                            defaultCustomUri = settings.defaultCustomSoundUri,
                            defaultCustomTitle = settings.defaultCustomSoundTitle,
                            onStartQuickTimer = viewModel::startQuickTimer,
                            onPause = viewModel::pauseTimer,
                            onResume = viewModel::resumeTimer,
                            onReset = viewModel::resetTimer,
                            onStop = viewModel::stopTimer,
                            onDeletePreset = viewModel::deleteQuickPreset,
                            onPreviewSound = { id, uri -> viewModel.previewSound(id, uri) }
                        )
                    }
                }
            }
        }
    }

    if (showIntervalEditor) {
        IntervalEditorSheet(
            initialPreset = editingInterval,
            defaultSound = settings.defaultSound,
            defaultCustomUri = settings.defaultCustomSoundUri,
            defaultCustomTitle = settings.defaultCustomSoundTitle,
            onPreviewSound = { id, uri -> viewModel.previewSound(id, uri) },
            onSave = { preset ->
                viewModel.saveIntervalPreset(preset)
                showIntervalEditor = false
            },
            onDismiss = { showIntervalEditor = false }
        )
    }

    if (showAlarmEditor) {
        RepeatAlarmEditorSheet(
            initialAlarm = editingAlarm,
            defaultSound = settings.defaultSound,
            defaultCustomUri = settings.defaultCustomSoundUri,
            defaultCustomTitle = settings.defaultCustomSoundTitle,
            onPreviewSound = { id, uri -> viewModel.previewSound(id, uri) },
            onSave = { alarm, enableNow ->
                viewModel.saveRepeatAlarm(alarm, enableNow)
                showAlarmEditor = false
            },
            onDismiss = { showAlarmEditor = false }
        )
    }

    if (showSettings) {
        SettingsSheet(
            settings = settings,
            onSelectTheme = viewModel::setThemeMode,
            onSelectDefaultSound = viewModel::setDefaultSound,
            onToggleAlarmStream = viewModel::setUseAlarmStream,
            onToggleKeepScreenOn = viewModel::setKeepScreenOn,
            onToggleCountdownBeeps = viewModel::setCountdownBeeps,
            onToggleVibrate = viewModel::setVibrateEnabled,
            onPreviewSound = { id, uri -> viewModel.previewSound(id, uri) },
            onSendTestAlert = viewModel::sendTestNotification,
            onDismiss = { showSettings = false }
        )
    }
}

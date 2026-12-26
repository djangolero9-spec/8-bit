package com.example

import android.app.Activity
import android.app.role.RoleManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppEntry
import com.example.model.LauncherTab
import com.example.ui.components.AppActionDialog
import com.example.ui.components.ConsoleChassisFrame
import com.example.ui.components.ConsoleHardwareDeck
import com.example.ui.components.CrtBootWrapper
import com.example.ui.components.QuickNoteDialog
import com.example.ui.components.RetroNavigationRail
import com.example.ui.components.RetroToastBanner
import com.example.ui.screens.AppDrawerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WidgetsManagerScreen
import com.example.ui.theme.BitBoyTheme
import com.example.ui.theme.RetroColors
import com.example.viewmodel.LauncherUiState
import com.example.viewmodel.LauncherViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    private lateinit var appWidgetManager: AppWidgetManager
    private lateinit var appWidgetHost: AppWidgetHost
    private var pendingAppWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val pkg = intent?.data?.schemeSpecificPart
            viewModel.refreshInstalledApps(changedPackage = pkg)
        }
    }

    private val pickWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val widgetId = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            configureOrAttachWidget(widgetId)
        } else {
            cleanupPendingWidget(widgetId)
        }
    }

    private val configureWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val widgetId = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingAppWidgetId)
            ?: pendingAppWidgetId
        if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            finalizeWidget(widgetId)
        } else {
            cleanupPendingWidget(widgetId)
        }
    }

    private val homeRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshTelemetry()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        appWidgetManager = AppWidgetManager.getInstance(this)
        appWidgetHost = AppWidgetHost(this, APPWIDGET_HOST_ID)

        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, packageReceiver, pkgFilter, ContextCompat.RECEIVER_EXPORTED)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            var toastMessage by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(Unit) {
                viewModel.toastMessage.collect { msg ->
                    toastMessage = msg
                    delay(2200)
                    if (toastMessage == msg) toastMessage = null
                }
            }

            BitBoyTheme(
                themeId = state.settings.themeId,
                batterySaver = state.settings.batterySaverEnabled,
            ) {
                val shouldPlayBoot = !state.bootPlayed &&
                    state.settings.crtBootAnimation &&
                    !state.settings.batterySaverEnabled

                CrtBootWrapper(
                    shouldAnimate = shouldPlayBoot,
                    onFinished = {
                        viewModel.markBootPlayed()
                        if (state.settings.soundEnabled && !state.settings.batterySaverEnabled) {
                            viewModel.soundEngine.playBootJingle()
                        }
                    },
                ) {
                    BitBoyLauncherRoot(
                        state = state,
                        toastMessage = toastMessage,
                        appWidgetHost = appWidgetHost,
                        appWidgetManager = appWidgetManager,
                        viewModel = viewModel,
                        onPickAndroidWidget = ::launchAndroidWidgetPicker,
                        onSetDefaultLauncher = ::requestDefaultLauncher,
                        onOpenAppInfo = ::openAppInfo,
                        onUninstallApp = ::uninstallApp,
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost.startListening() }
        viewModel.refreshTelemetry()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshTelemetry()
    }

    override fun onStop() {
        super.onStop()
        runCatching { appWidgetHost.stopListening() }
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { unregisterReceiver(packageReceiver) }
    }

    private fun launchAndroidWidgetPicker() {
        runCatching {
            val id = appWidgetHost.allocateAppWidgetId()
            pendingAppWidgetId = id
            val pickIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            }
            pickWidgetLauncher.launch(pickIntent)
        }
    }

    private fun configureOrAttachWidget(widgetId: Int) {
        val info = appWidgetManager.getAppWidgetInfo(widgetId)
        if (info?.configure != null) {
            pendingAppWidgetId = widgetId
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = info.configure
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            }
            configureWidgetLauncher.launch(intent)
        } else {
            finalizeWidget(widgetId)
        }
    }

    private fun finalizeWidget(widgetId: Int) {
        val info = appWidgetManager.getAppWidgetInfo(widgetId)
        val heightDp = (info?.minHeight ?: 160).coerceIn(110, 280)
        viewModel.addAndroidWidget(widgetId, heightDp)
        pendingAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private fun cleanupPendingWidget(widgetId: Int) {
        val idToDelete = if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) widgetId else pendingAppWidgetId
        if (idToDelete != AppWidgetManager.INVALID_APPWIDGET_ID) {
            runCatching { appWidgetHost.deleteAppWidgetId(idToDelete) }
        }
        pendingAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private fun requestDefaultLauncher() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) && !roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                    homeRoleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    return
                }
            }
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }
    }

    private fun openAppInfo(pkg: String) {
        runCatching {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$pkg")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }
    }

    private fun uninstallApp(pkg: String) {
        runCatching {
            startActivity(
                Intent(Intent.ACTION_DELETE).apply {
                    data = Uri.parse("package:$pkg")
                },
            )
        }
    }

    companion object {
        private const val APPWIDGET_HOST_ID = 1024
    }
}

@Composable
private fun BitBoyLauncherRoot(
    state: LauncherUiState,
    toastMessage: String?,
    appWidgetHost: AppWidgetHost,
    appWidgetManager: AppWidgetManager,
    viewModel: LauncherViewModel,
    onPickAndroidWidget: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
) {
    val palette = RetroColors
    var actionTargetApp by remember { mutableStateOf<AppEntry?>(null) }
    var showNoteDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = state.currentTab != LauncherTab.HOME) {
        viewModel.handleBackPressed()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        ConsoleChassisFrame(
            batterySaver = state.settings.batterySaverEnabled,
            crtScanlinesEnabled = state.settings.crtScanlinesEnabled,
            crtIntensity = state.settings.crtIntensity,
            bottomDeck = {
                if (!useRail) {
                    ConsoleHardwareDeck(
                        currentTab = state.currentTab,
                        dockApps = state.dockShortcuts,
                        batterySaver = state.settings.batterySaverEnabled,
                        onSelectTab = viewModel::selectTab,
                        onBack = { viewModel.handleBackPressed() },
                        onDockAppClick = viewModel::launchApp,
                        onDockAppLongClick = { app ->
                            viewModel.soundEngine.playTap()
                            actionTargetApp = app
                        },
                    )
                }
            },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background),
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        RetroNavigationRail(
                            currentTab = state.currentTab,
                            onSelectTab = viewModel::selectTab,
                        )
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        if (state.isLoading) {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                CircularProgressIndicator(color = palette.primary)
                                Text(
                                    text = "PIXELANDO APPS...",
                                    color = palette.primary,
                                    modifier = Modifier.padding(top = 12.dp),
                                )
                            }
                        } else {
                            val batterySaver = state.settings.batterySaverEnabled
                            AnimatedContent(
                                targetState = state.currentTab,
                                transitionSpec = {
                                    if (batterySaver) {
                                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                    } else {
                                        (slideInHorizontally(tween(180)) { it / 6 } + fadeIn(tween(180))) togetherWith
                                            (slideOutHorizontally(tween(150)) { -it / 6 } + fadeOut(tween(150)))
                                    }
                                },
                                label = "tab_transition",
                            ) { tab ->
                                when (tab) {
                                    LauncherTab.HOME -> HomeScreen(
                                        state = state,
                                        appWidgetHost = appWidgetHost,
                                        appWidgetManager = appWidgetManager,
                                        onAppClick = viewModel::launchApp,
                                        onAppLongClick = { app ->
                                            viewModel.soundEngine.playTap()
                                            actionTargetApp = app
                                        },
                                        onToggleBatterySaver = {
                                            viewModel.setBatterySaver(!state.settings.batterySaverEnabled)
                                        },
                                        onOpenAppsDrawer = { viewModel.selectTab(LauncherTab.APPS) },
                                        onOpenWidgetsManager = { viewModel.selectTab(LauncherTab.WIDGETS) },
                                        onEditQuickNote = {
                                            viewModel.soundEngine.playTap()
                                            showNoteDialog = true
                                        },
                                    )
                                    LauncherTab.APPS -> AppDrawerScreen(
                                        state = state,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onSortChange = viewModel::setSortMode,
                                        onAppClick = viewModel::launchApp,
                                        onAppLongClick = { app ->
                                            viewModel.soundEngine.playTap()
                                            actionTargetApp = app
                                        },
                                    )
                                    LauncherTab.WIDGETS -> WidgetsManagerScreen(
                                        state = state,
                                        onAddBuiltIn = viewModel::addBuiltInWidget,
                                        onAddAndroidWidget = onPickAndroidWidget,
                                        onMoveWidget = viewModel::moveWidget,
                                        onResizeWidget = viewModel::resizeWidget,
                                        onRemoveWidget = { widget ->
                                            widget.appWidgetId?.let { id ->
                                                runCatching { appWidgetHost.deleteAppWidgetId(id) }
                                            }
                                            viewModel.removeWidget(widget)
                                        },
                                    )
                                    LauncherTab.SETTINGS -> SettingsScreen(
                                        state = state,
                                        onSelectTheme = viewModel::setTheme,
                                        onSelectGridSize = viewModel::setIconGridSize,
                                        onToggleBayer = viewModel::setBayerDither,
                                        onToggleOutline = viewModel::setShowIconOutline,
                                        onSelectMatchMode = viewModel::setColorMatchMode,
                                        onToggleBatterySaver = viewModel::setBatterySaver,
                                        onToggleCrtScanlines = viewModel::setCrtScanlines,
                                        onChangeCrtIntensity = viewModel::setCrtIntensity,
                                        onToggleCrtBoot = viewModel::setCrtBootAnimation,
                                        onToggleSound = viewModel::setSoundEnabled,
                                        onChangeVolume = viewModel::setSoundVolume,
                                        onTestSound = viewModel::testSound,
                                        onSetDefaultLauncher = onSetDefaultLauncher,
                                    )
                                }
                            }
                        }

                        if (toastMessage != null) {
                            RetroToastBanner(
                                message = toastMessage,
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }
                }
            }
        }
    }

    actionTargetApp?.let { app ->
        AppActionDialog(
            app = app,
            batterySaver = state.settings.batterySaverEnabled,
            onDismiss = { actionTargetApp = null },
            onLaunch = { viewModel.launchApp(app) },
            onPinGrid = { viewModel.pinToGrid(app) },
            onPinDock = { viewModel.pinToDock(app) },
            onUnpin = { viewModel.unpinShortcut(app) },
            onMoveLeft = { viewModel.moveShortcut(app, -1) },
            onMoveRight = { viewModel.moveShortcut(app, 1) },
            onRename = { newName -> viewModel.renameApp(app, newName) },
            onOpenAppInfo = { onOpenAppInfo(app.packageName) },
            onUninstall = { onUninstallApp(app.packageName) },
        )
    }

    if (showNoteDialog) {
        QuickNoteDialog(
            initialNote = state.settings.quickNoteText,
            batterySaver = state.settings.batterySaverEnabled,
            onDismiss = { showNoteDialog = false },
            onSave = viewModel::setQuickNote,
        )
    }
}

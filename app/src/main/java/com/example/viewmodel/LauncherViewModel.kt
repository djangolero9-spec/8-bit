package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LauncherDatabase
import com.example.data.LauncherRepository
import com.example.data.PlacedWidgetEntity
import com.example.data.PinnedShortcutEntity
import com.example.data.RawInstalledApp
import com.example.data.SettingsRepository
import com.example.engine.ChiptuneSoundEngine
import com.example.engine.PixelIconEngine
import com.example.model.AppEntry
import com.example.model.AppSortMode
import com.example.model.ColorMatchMode
import com.example.model.IconGridSize
import com.example.model.LauncherSettings
import com.example.model.LauncherTab
import com.example.model.RetroPalettes
import com.example.model.RetroThemeId
import com.example.model.ShortcutSlotType
import com.example.model.SystemTelemetry
import com.example.model.WidgetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LauncherUiState(
    val isLoading: Boolean = true,
    val settings: LauncherSettings = LauncherSettings(),
    val currentTab: LauncherTab = LauncherTab.HOME,
    val searchQuery: String = "",
    val allApps: List<AppEntry> = emptyList(),
    val filteredApps: List<AppEntry> = emptyList(),
    val gridShortcuts: List<AppEntry> = emptyList(),
    val dockShortcuts: List<AppEntry> = emptyList(),
    val widgets: List<PlacedWidgetEntity> = emptyList(),
    val telemetry: SystemTelemetry = SystemTelemetry(),
    val previewOriginal: Bitmap? = null,
    val previewPixelated: Bitmap? = null,
    val bootPlayed: Boolean = false,
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val pixelIconEngine = PixelIconEngine()
    val soundEngine = ChiptuneSoundEngine()

    private val db = LauncherDatabase.getInstance(application)
    private val settingsRepo = SettingsRepository(application)
    private val repo = LauncherRepository(application, db.launcherDao(), pixelIconEngine)

    private val rawAppsFlow = MutableStateFlow<List<RawInstalledApp>>(emptyList())
    private val currentTabFlow = MutableStateFlow(LauncherTab.HOME)
    private val searchQueryFlow = MutableStateFlow("")
    private val telemetryFlow = MutableStateFlow(repo.readTelemetry())
    private val isLoadingFlow = MutableStateFlow(true)
    private val bootPlayedFlow = MutableStateFlow(false)

    private val previewSampleOriginal: Bitmap = pixelIconEngine.createPreviewSampleIcon(64)

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val latestShortcuts = MutableStateFlow<List<PinnedShortcutEntity>>(emptyList())
    private val latestWidgets = MutableStateFlow<List<PlacedWidgetEntity>>(emptyList())

    val uiState: StateFlow<LauncherUiState> = combine(
        rawAppsFlow,
        repo.shortcutsFlow,
        repo.widgetsFlow,
        settingsRepo.settingsFlow,
        combine(currentTabFlow, searchQueryFlow, telemetryFlow, isLoadingFlow, bootPlayedFlow) { tab, query, telemetry, loading, boot ->
            UiMeta(tab, query, telemetry, loading, boot)
        },
    ) { rawApps, shortcuts, widgets, settings, meta ->
        soundEngine.enabled = settings.soundEnabled && !settings.batterySaverEnabled
        soundEngine.volume = settings.soundVolume

        latestShortcuts.value = shortcuts
        latestWidgets.value = widgets

        val shortcutMap = shortcuts.associateBy { it.packageName }
        val appEntries = rawApps.map { raw ->
            val shortcut = shortcutMap[raw.packageName]
            val pixelBmp = repo.convertIconForSettings(raw, settings)
            AppEntry(
                packageName = raw.packageName,
                originalLabel = raw.label,
                displayLabel = shortcut?.customLabel?.takeIf { it.isNotBlank() } ?: raw.label,
                pixelIcon = pixelBmp,
                isPinnedGrid = shortcut?.slotType == ShortcutSlotType.GRID.id,
                isPinnedDock = shortcut?.slotType == ShortcutSlotType.DOCK.id,
                pinPosition = shortcut?.position ?: Int.MAX_VALUE,
                lastLaunchedAt = shortcut?.lastLaunchedAt ?: 0L,
                customLabel = shortcut?.customLabel,
            )
        }

        val gridShortcuts = appEntries.filter { it.isPinnedGrid }.sortedBy { it.pinPosition }
        val dockShortcuts = appEntries.filter { it.isPinnedDock }.sortedBy { it.pinPosition }

        val query = meta.searchQuery.trim().lowercase()
        val matched = if (query.isEmpty()) {
            appEntries
        } else {
            appEntries.filter {
                it.displayLabel.lowercase().contains(query) ||
                    it.originalLabel.lowercase().contains(query) ||
                    it.packageName.lowercase().contains(query)
            }
        }
        val sortedApps = when (settings.sortMode) {
            AppSortMode.ALPHABETICAL -> matched.sortedBy { it.displayLabel.lowercase() }
            AppSortMode.RECENT -> matched.sortedWith(
                compareByDescending<AppEntry> { it.lastLaunchedAt }.thenBy { it.displayLabel.lowercase() },
            )
            AppSortMode.PINNED_FIRST -> matched.sortedWith(
                compareByDescending<AppEntry> { it.isPinnedDock || it.isPinnedGrid }.thenBy { it.displayLabel.lowercase() },
            )
        }

        // Convert live preview icon for Settings Antes/Después widget
        val activePalette = RetroPalettes.get(settings.themeId, settings.batterySaverEnabled)
        val scaledPreview = Bitmap.createScaledBitmap(
            previewSampleOriginal,
            settings.iconGridSize.pixels,
            settings.iconGridSize.pixels,
            true,
        )
        val useLuma = when (settings.colorMatchMode) {
            ColorMatchMode.AUTO -> settings.themeId.isMonochromeLadder
            ColorMatchMode.LUMINANCE -> true
            ColorMatchMode.PERCEPTUAL_RGB -> false
        }
        val previewPixel = pixelIconEngine.convertBitmap(
            source = scaledPreview,
            palette = activePalette,
            useBayerDither = settings.useBayerDither,
            useLuminance = useLuma,
            showOutline = settings.showIconOutline,
        )
        if (scaledPreview !== previewSampleOriginal) scaledPreview.recycle()

        LauncherUiState(
            isLoading = meta.isLoading,
            settings = settings,
            currentTab = meta.tab,
            searchQuery = meta.searchQuery,
            allApps = appEntries,
            filteredApps = sortedApps,
            gridShortcuts = gridShortcuts,
            dockShortcuts = dockShortcuts,
            widgets = widgets,
            telemetry = meta.telemetry,
            previewOriginal = previewSampleOriginal,
            previewPixelated = previewPixel,
            bootPlayed = meta.bootPlayed,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = LauncherUiState(isLoading = true),
        )

    init {
        refreshInstalledApps(seedDefaults = true)
    }

    fun refreshInstalledApps(changedPackage: String? = null, seedDefaults: Boolean = false) {
        viewModelScope.launch {
            if (changedPackage != null) {
                pixelIconEngine.invalidatePackage(changedPackage)
            }
            val apps = repo.loadInstalledApps()
            if (seedDefaults) {
                repo.seedDefaultsIfNeeded(apps)
            }
            rawAppsFlow.value = apps
            telemetryFlow.value = repo.readTelemetry()
            isLoadingFlow.value = false
        }
    }

    fun refreshTelemetry() {
        telemetryFlow.value = repo.readTelemetry()
    }

    fun markBootPlayed() {
        bootPlayedFlow.value = true
    }

    fun selectTab(tab: LauncherTab) {
        if (currentTabFlow.value != tab) {
            soundEngine.playSelect()
            currentTabFlow.value = tab
        } else {
            soundEngine.playTap()
        }
    }

    fun handleBackPressed(): Boolean {
        return if (currentTabFlow.value != LauncherTab.HOME) {
            soundEngine.playBack()
            currentTabFlow.value = LauncherTab.HOME
            true
        } else {
            false
        }
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun launchApp(app: AppEntry) {
        val launched = repo.launchApp(app.packageName)
        if (launched) {
            soundEngine.playLaunch()
            viewModelScope.launch { repo.recordLaunch(app.packageName) }
        } else {
            soundEngine.playError()
            _toastMessage.tryEmit("No se pudo abrir ${app.displayLabel}")
        }
    }

    fun pinToGrid(app: AppEntry) {
        soundEngine.playToggle(true)
        viewModelScope.launch {
            repo.pinShortcut(app.packageName, ShortcutSlotType.GRID)
            _toastMessage.tryEmit("${app.displayLabel} fijada en Inicio")
        }
    }

    fun pinToDock(app: AppEntry) {
        val currentDock = latestShortcuts.value.filter { it.slotType == ShortcutSlotType.DOCK.id }
        if (currentDock.size >= 4 && currentDock.none { it.packageName == app.packageName }) {
            soundEngine.playError()
            _toastMessage.tryEmit("El dock admite máximo 4 apps")
            return
        }
        soundEngine.playToggle(true)
        viewModelScope.launch {
            repo.pinShortcut(app.packageName, ShortcutSlotType.DOCK)
            _toastMessage.tryEmit("${app.displayLabel} fijada en el Dock")
        }
    }

    fun unpinShortcut(app: AppEntry) {
        soundEngine.playToggle(false)
        viewModelScope.launch {
            repo.unpinShortcut(app.packageName)
            _toastMessage.tryEmit("${app.displayLabel} quitada de Inicio")
        }
    }

    fun renameApp(app: AppEntry, newName: String) {
        soundEngine.playSelect()
        viewModelScope.launch {
            repo.updateShortcutLabel(app.packageName, newName)
            _toastMessage.tryEmit("Etiqueta actualizada")
        }
    }

    fun moveShortcut(app: AppEntry, delta: Int) {
        soundEngine.playTap()
        val slot = if (app.isPinnedDock) ShortcutSlotType.DOCK else ShortcutSlotType.GRID
        viewModelScope.launch {
            repo.moveShortcut(app.packageName, slot, delta, latestShortcuts.value)
        }
    }

    fun addBuiltInWidget(type: WidgetType) {
        soundEngine.playToggle(true)
        viewModelScope.launch {
            repo.addBuiltInWidget(type)
            _toastMessage.tryEmit("Widget ${type.displayName} añadido")
        }
    }

    fun addAndroidWidget(appWidgetId: Int, heightDp: Int = 160) {
        soundEngine.playToggle(true)
        viewModelScope.launch {
            repo.addAndroidWidget(appWidgetId, heightDp)
            _toastMessage.tryEmit("Widget Android añadido")
        }
    }

    fun moveWidget(widgetId: Long, delta: Int) {
        soundEngine.playTap()
        viewModelScope.launch {
            repo.moveWidget(widgetId, delta, latestWidgets.value)
        }
    }

    fun resizeWidget(widget: PlacedWidgetEntity, deltaDp: Int) {
        soundEngine.playTap()
        val next = (widget.heightDp + deltaDp).coerceIn(76, 320)
        viewModelScope.launch {
            repo.updateWidget(widget.copy(heightDp = next))
        }
    }

    fun removeWidget(widget: PlacedWidgetEntity) {
        soundEngine.playToggle(false)
        viewModelScope.launch {
            repo.deleteWidget(widget.id)
            _toastMessage.tryEmit("Widget eliminado")
        }
    }

    // Settings mutations
    fun setTheme(themeId: RetroThemeId) {
        soundEngine.playSelect()
        viewModelScope.launch { settingsRepo.setTheme(themeId) }
    }

    fun setIconGridSize(size: IconGridSize) {
        soundEngine.playTap()
        viewModelScope.launch { settingsRepo.setIconGridSize(size) }
    }

    fun setBayerDither(enabled: Boolean) {
        soundEngine.playToggle(enabled)
        viewModelScope.launch { settingsRepo.setBayerDither(enabled) }
    }

    fun setShowIconOutline(enabled: Boolean) {
        soundEngine.playToggle(enabled)
        viewModelScope.launch { settingsRepo.setShowIconOutline(enabled) }
    }

    fun setColorMatchMode(mode: ColorMatchMode) {
        soundEngine.playTap()
        viewModelScope.launch { settingsRepo.setColorMatchMode(mode) }
    }

    fun setCrtScanlines(enabled: Boolean) {
        soundEngine.playToggle(enabled)
        viewModelScope.launch { settingsRepo.setCrtScanlines(enabled) }
    }

    fun setCrtIntensity(value: Float) {
        viewModelScope.launch { settingsRepo.setCrtIntensity(value) }
    }

    fun setCrtBootAnimation(enabled: Boolean) {
        soundEngine.playToggle(enabled)
        viewModelScope.launch { settingsRepo.setCrtBootAnimation(enabled) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        soundEngine.enabled = enabled
        if (enabled) soundEngine.playToggle(true)
        viewModelScope.launch { settingsRepo.setSoundEnabled(enabled) }
    }

    fun setSoundVolume(value: Float) {
        soundEngine.volume = value
        viewModelScope.launch { settingsRepo.setSoundVolume(value) }
    }

    fun testSound() {
        val prev = soundEngine.enabled
        soundEngine.enabled = true
        soundEngine.playLaunch()
        soundEngine.enabled = prev
    }

    fun setBatterySaver(enabled: Boolean) {
        if (!enabled) soundEngine.playToggle(true)
        viewModelScope.launch {
            settingsRepo.setBatterySaver(enabled)
            _toastMessage.tryEmit(
                if (enabled) "Modo Ahorro activado (CRT y bucles en pausa)" else "Modo Ahorro desactivado",
            )
        }
    }

    fun setQuickNote(note: String) {
        soundEngine.playSelect()
        viewModelScope.launch {
            settingsRepo.setQuickNote(note)
            _toastMessage.tryEmit("Nota retro guardada")
        }
    }

    fun setSortMode(mode: AppSortMode) {
        soundEngine.playTap()
        viewModelScope.launch { settingsRepo.setSortMode(mode) }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }

    private data class UiMeta(
        val tab: LauncherTab,
        val searchQuery: String,
        val telemetry: SystemTelemetry,
        val isLoading: Boolean,
        val bootPlayed: Boolean,
    )
}

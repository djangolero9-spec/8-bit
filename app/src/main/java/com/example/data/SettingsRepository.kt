package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSortMode
import com.example.model.ColorMatchMode
import com.example.model.IconGridSize
import com.example.model.LauncherSettings
import com.example.model.RetroThemeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(name = "bitboy_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val ICON_GRID_SIZE = intPreferencesKey("icon_grid_size")
        val USE_BAYER_DITHER = booleanPreferencesKey("use_bayer_dither")
        val SHOW_ICON_OUTLINE = booleanPreferencesKey("show_icon_outline")
        val COLOR_MATCH_MODE = stringPreferencesKey("color_match_mode")
        val CRT_SCANLINES = booleanPreferencesKey("crt_scanlines")
        val CRT_INTENSITY = floatPreferencesKey("crt_intensity")
        val CRT_BOOT_ANIM = booleanPreferencesKey("crt_boot_anim")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val BATTERY_SAVER = booleanPreferencesKey("battery_saver")
        val QUICK_NOTE = stringPreferencesKey("quick_note")
        val SORT_MODE = stringPreferencesKey("sort_mode")
    }

    val settingsFlow: Flow<LauncherSettings> = context.launcherDataStore.data.map { prefs ->
        LauncherSettings(
            themeId = RetroThemeId.fromId(prefs[Keys.THEME_ID] ?: RetroThemeId.GAMEBOY.id),
            iconGridSize = IconGridSize.fromPixels(prefs[Keys.ICON_GRID_SIZE] ?: IconGridSize.CLASSIC_16.pixels),
            useBayerDither = prefs[Keys.USE_BAYER_DITHER] ?: true,
            showIconOutline = prefs[Keys.SHOW_ICON_OUTLINE] ?: true,
            colorMatchMode = ColorMatchMode.fromId(prefs[Keys.COLOR_MATCH_MODE] ?: ColorMatchMode.AUTO.id),
            crtScanlinesEnabled = prefs[Keys.CRT_SCANLINES] ?: true,
            crtIntensity = prefs[Keys.CRT_INTENSITY] ?: 0.55f,
            crtBootAnimation = prefs[Keys.CRT_BOOT_ANIM] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            soundVolume = prefs[Keys.SOUND_VOLUME] ?: 0.65f,
            batterySaverEnabled = prefs[Keys.BATTERY_SAVER] ?: false,
            quickNoteText = prefs[Keys.QUICK_NOTE] ?: "¡MODO 8 BITS ACTIVO! PULSA PARA EDITAR...",
            sortMode = AppSortMode.fromId(prefs[Keys.SORT_MODE] ?: AppSortMode.ALPHABETICAL.id),
        )
    }

    suspend fun setTheme(themeId: RetroThemeId) {
        context.launcherDataStore.edit { it[Keys.THEME_ID] = themeId.id }
    }

    suspend fun setIconGridSize(size: IconGridSize) {
        context.launcherDataStore.edit { it[Keys.ICON_GRID_SIZE] = size.pixels }
    }

    suspend fun setBayerDither(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.USE_BAYER_DITHER] = enabled }
    }

    suspend fun setShowIconOutline(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_ICON_OUTLINE] = enabled }
    }

    suspend fun setColorMatchMode(mode: ColorMatchMode) {
        context.launcherDataStore.edit { it[Keys.COLOR_MATCH_MODE] = mode.id }
    }

    suspend fun setCrtScanlines(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.CRT_SCANLINES] = enabled }
    }

    suspend fun setCrtIntensity(value: Float) {
        context.launcherDataStore.edit { it[Keys.CRT_INTENSITY] = value.coerceIn(0.1f, 1.0f) }
    }

    suspend fun setCrtBootAnimation(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.CRT_BOOT_ANIM] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setSoundVolume(value: Float) {
        context.launcherDataStore.edit { it[Keys.SOUND_VOLUME] = value.coerceIn(0f, 1f) }
    }

    suspend fun setBatterySaver(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.BATTERY_SAVER] = enabled }
    }

    suspend fun setQuickNote(note: String) {
        context.launcherDataStore.edit { it[Keys.QUICK_NOTE] = note.take(180) }
    }

    suspend fun setSortMode(mode: AppSortMode) {
        context.launcherDataStore.edit { it[Keys.SORT_MODE] = mode.id }
    }
}

package com.example.model

import android.graphics.Bitmap

enum class IconGridSize(val pixels: Int, val label: String) {
    RETRO_12(12, "12x12"),
    CLASSIC_16(16, "16x16"),
    DETAIL_24(24, "24x24"),
    ;

    companion object {
        fun fromPixels(px: Int): IconGridSize = entries.find { it.pixels == px } ?: CLASSIC_16
    }
}

enum class ColorMatchMode(val id: String, val label: String) {
    AUTO("auto", "Auto según tema"),
    LUMINANCE("luminance", "Luminancia (monocromo)"),
    PERCEPTUAL_RGB("rgb", "Color cercano RGB"),
    ;

    companion object {
        fun fromId(id: String): ColorMatchMode = entries.find { it.id == id } ?: AUTO
    }
}

enum class AppSortMode(val id: String, val label: String) {
    ALPHABETICAL("alpha", "A - Z"),
    RECENT("recent", "Recientes"),
    PINNED_FIRST("pinned", "Fijadas primero"),
    ;

    companion object {
        fun fromId(id: String): AppSortMode = entries.find { it.id == id } ?: ALPHABETICAL
    }
}

enum class LauncherTab(val route: String) {
    HOME("home"),
    APPS("apps"),
    WIDGETS("widgets"),
    SETTINGS("settings"),
}

enum class ShortcutSlotType(val id: String) {
    GRID("GRID"),
    DOCK("DOCK"),
    ;

    companion object {
        fun fromId(id: String): ShortcutSlotType = entries.find { it.id == id } ?: GRID
    }
}

enum class WidgetType(val id: String, val displayName: String, val description: String) {
    CLOCK("CLOCK", "Reloj Digital", "Hora y fecha en fuente arcade"),
    BATTERY("BATTERY", "Monitor Batería", "Nivel, carga y estado térmico"),
    SYSTEM("SYSTEM", "Sistema & Red", "Almacenamiento libre y conexión"),
    NOTE("NOTE", "Banner Nota", "Nota rápida personalizable 8 bits"),
    ANDROID_WIDGET("ANDROID_WIDGET", "Widget Android", "Widget externo del sistema"),
    ;

    companion object {
        fun fromId(id: String): WidgetType = entries.find { it.id == id } ?: CLOCK
    }
}

data class LauncherSettings(
    val themeId: RetroThemeId = RetroThemeId.GAMEBOY,
    val iconGridSize: IconGridSize = IconGridSize.CLASSIC_16,
    val useBayerDither: Boolean = true,
    val showIconOutline: Boolean = true,
    val colorMatchMode: ColorMatchMode = ColorMatchMode.AUTO,
    val crtScanlinesEnabled: Boolean = true,
    val crtIntensity: Float = 0.55f,
    val crtBootAnimation: Boolean = true,
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.65f,
    val batterySaverEnabled: Boolean = false,
    val quickNoteText: String = "¡MODO 8 BITS ACTIVO! PULSA PARA EDITAR...",
    val sortMode: AppSortMode = AppSortMode.ALPHABETICAL,
)

data class AppEntry(
    val packageName: String,
    val originalLabel: String,
    val displayLabel: String,
    val pixelIcon: Bitmap?,
    val isPinnedGrid: Boolean = false,
    val isPinnedDock: Boolean = false,
    val pinPosition: Int = Int.MAX_VALUE,
    val lastLaunchedAt: Long = 0L,
    val customLabel: String? = null,
)

data class SystemTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val batteryTempC: Float = 28.0f,
    val freeStorageGb: Float = 0f,
    val totalStorageGb: Float = 0f,
    val networkLabel: String = "SIN RED",
    val isDefaultLauncher: Boolean = false,
)

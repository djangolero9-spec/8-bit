package com.example.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.example.engine.PixelIconEngine
import com.example.model.LauncherSettings
import com.example.model.ShortcutSlotType
import com.example.model.SystemTelemetry
import com.example.model.WidgetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class RawInstalledApp(
    val packageName: String,
    val label: String,
    val iconDrawable: android.graphics.drawable.Drawable,
)

class LauncherRepository(
    private val context: Context,
    private val dao: LauncherDao,
    val pixelIconEngine: PixelIconEngine,
) {
    private val pm: PackageManager = context.packageManager

    val shortcutsFlow: Flow<List<PinnedShortcutEntity>> = dao.observeShortcuts()
    val widgetsFlow: Flow<List<PlacedWidgetEntity>> = dao.observeWidgets()

    suspend fun seedDefaultsIfNeeded(installedPackages: List<RawInstalledApp>) = withContext(Dispatchers.IO) {
        if (dao.countWidgets() == 0) {
            dao.insertWidget(
                PlacedWidgetEntity(
                    widgetType = WidgetType.CLOCK.id,
                    heightDp = 110,
                    position = 0,
                    visible = true,
                ),
            )
            dao.insertWidget(
                PlacedWidgetEntity(
                    widgetType = WidgetType.BATTERY.id,
                    heightDp = 82,
                    position = 1,
                    visible = true,
                ),
            )
        }
        // Seed up to 8 visible shortcuts on first install if user has none pinned yet.
        val existingCount = dao.maxShortcutPosition(ShortcutSlotType.GRID.id)
        val dockCount = dao.maxShortcutPosition(ShortcutSlotType.DOCK.id)
        if (existingCount == null && dockCount == null && installedPackages.isNotEmpty()) {
            val dockCandidates = installedPackages.take(4)
            dockCandidates.forEachIndexed { idx, app ->
                dao.upsertShortcut(
                    PinnedShortcutEntity(
                        packageName = app.packageName,
                        slotType = ShortcutSlotType.DOCK.id,
                        position = idx,
                    ),
                )
            }
            val gridCandidates = installedPackages.drop(4).take(8)
            gridCandidates.forEachIndexed { idx, app ->
                dao.upsertShortcut(
                    PinnedShortcutEntity(
                        packageName = app.packageName,
                        slotType = ShortcutSlotType.GRID.id,
                        position = idx,
                    ),
                )
            }
        }
    }

    suspend fun loadInstalledApps(): List<RawInstalledApp> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val myPkg = context.packageName
        resolveInfos
            .asSequence()
            .filter { it.activityInfo?.packageName != null && it.activityInfo.packageName != myPkg }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
                val drawable = runCatching { info.loadIcon(pm) }.getOrElse { pm.defaultActivityIcon }
                RawInstalledApp(packageName = pkg, label = label, iconDrawable = drawable)
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    suspend fun pinShortcut(pkg: String, slotType: ShortcutSlotType) = withContext(Dispatchers.IO) {
        val existing = dao.getShortcut(pkg)
        val nextPos = (dao.maxShortcutPosition(slotType.id) ?: -1) + 1
        dao.upsertShortcut(
            PinnedShortcutEntity(
                packageName = pkg,
                customLabel = existing?.customLabel,
                slotType = slotType.id,
                position = nextPos,
                lastLaunchedAt = existing?.lastLaunchedAt ?: 0L,
            ),
        )
    }

    suspend fun unpinShortcut(pkg: String) = withContext(Dispatchers.IO) {
        dao.deleteShortcut(pkg)
    }

    suspend fun updateShortcutLabel(pkg: String, customLabel: String?) = withContext(Dispatchers.IO) {
        val clean = customLabel?.trim()?.takeIf { it.isNotEmpty() }
        val existing = dao.getShortcut(pkg)
        if (existing != null) {
            dao.upsertShortcut(existing.copy(customLabel = clean))
        } else if (clean != null) {
            val nextPos = (dao.maxShortcutPosition(ShortcutSlotType.GRID.id) ?: -1) + 1
            dao.upsertShortcut(
                PinnedShortcutEntity(
                    packageName = pkg,
                    customLabel = clean,
                    slotType = ShortcutSlotType.GRID.id,
                    position = nextPos,
                ),
            )
        }
    }

    suspend fun moveShortcut(pkg: String, slotType: ShortcutSlotType, delta: Int, ordered: List<PinnedShortcutEntity>) =
        withContext(Dispatchers.IO) {
            val slotItems = ordered.filter { it.slotType == slotType.id }.sortedBy { it.position }.toMutableList()
            val idx = slotItems.indexOfFirst { it.packageName == pkg }
            if (idx == -1) return@withContext
            val targetIdx = (idx + delta).coerceIn(0, slotItems.lastIndex)
            if (targetIdx == idx) return@withContext
            val item = slotItems.removeAt(idx)
            slotItems.add(targetIdx, item)
            slotItems.forEachIndexed { pos, entity ->
                if (entity.position != pos) {
                    dao.upsertShortcut(entity.copy(position = pos))
                }
            }
        }

    suspend fun recordLaunch(pkg: String) = withContext(Dispatchers.IO) {
        val existing = dao.getShortcut(pkg)
        if (existing != null) {
            dao.upsertShortcut(existing.copy(lastLaunchedAt = System.currentTimeMillis()))
        }
    }

    suspend fun addBuiltInWidget(type: WidgetType): Long = withContext(Dispatchers.IO) {
        val nextPos = (dao.maxWidgetPosition() ?: -1) + 1
        val defaultHeight = when (type) {
            WidgetType.CLOCK -> 112
            WidgetType.BATTERY -> 84
            WidgetType.SYSTEM -> 96
            WidgetType.NOTE -> 96
            WidgetType.ANDROID_WIDGET -> 160
        }
        dao.insertWidget(
            PlacedWidgetEntity(
                widgetType = type.id,
                appWidgetId = null,
                heightDp = defaultHeight,
                position = nextPos,
                visible = true,
            ),
        )
    }

    suspend fun addAndroidWidget(appWidgetId: Int, heightDp: Int): Long = withContext(Dispatchers.IO) {
        val nextPos = (dao.maxWidgetPosition() ?: -1) + 1
        dao.insertWidget(
            PlacedWidgetEntity(
                widgetType = WidgetType.ANDROID_WIDGET.id,
                appWidgetId = appWidgetId,
                heightDp = heightDp.coerceIn(96, 360),
                position = nextPos,
                visible = true,
            ),
        )
    }

    suspend fun updateWidget(entity: PlacedWidgetEntity) = withContext(Dispatchers.IO) {
        dao.updateWidget(entity)
    }

    suspend fun moveWidget(widgetId: Long, delta: Int, ordered: List<PlacedWidgetEntity>) = withContext(Dispatchers.IO) {
        val list = ordered.sortedBy { it.position }.toMutableList()
        val idx = list.indexOfFirst { it.id == widgetId }
        if (idx == -1) return@withContext
        val target = (idx + delta).coerceIn(0, list.lastIndex)
        if (target == idx) return@withContext
        val moved = list.removeAt(idx)
        list.add(target, moved)
        list.forEachIndexed { pos, item ->
            if (item.position != pos) dao.updateWidget(item.copy(position = pos))
        }
    }

    suspend fun deleteWidget(widgetId: Long) = withContext(Dispatchers.IO) {
        dao.deleteWidget(widgetId)
    }

    fun convertIconForSettings(raw: RawInstalledApp, settings: LauncherSettings): android.graphics.Bitmap {
        return pixelIconEngine.getCachedOrConvert(
            packageName = raw.packageName,
            drawable = raw.iconDrawable,
            themeId = settings.themeId,
            batterySaver = settings.batterySaverEnabled,
            gridSize = settings.iconGridSize,
            useBayerDither = settings.useBayerDither,
            showOutline = settings.showIconOutline,
            matchMode = settings.colorMatchMode,
        )
    }

    fun readTelemetry(): SystemTelemetry {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 280) ?: 280

        val (freeGb, totalGb) = runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val free = (stat.availableBlocksLong * stat.blockSizeLong) / (1024f * 1024f * 1024f)
            val total = (stat.blockCountLong * stat.blockSizeLong) / (1024f * 1024f * 1024f)
            free to total
        }.getOrDefault(0f to 0f)

        val networkLabel = runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork
            val caps = cm?.getNetworkCapabilities(network)
            when {
                caps == null -> "OFFLINE"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WIFI"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "MÓVIL"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "LAN"
                else -> "ONLINE"
            }
        }.getOrDefault("OFFLINE")

        val isDefault = runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveActivity(homeIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            resolved?.activityInfo?.packageName == context.packageName
        }.getOrDefault(false)

        return SystemTelemetry(
            batteryPercent = batteryPct.coerceIn(0, 100),
            isCharging = isCharging,
            batteryTempC = tempTenths / 10f,
            freeStorageGb = freeGb,
            totalStorageGb = totalGb,
            networkLabel = networkLabel,
            isDefaultLauncher = isDefault,
        )
    }

    fun launchApp(packageName: String): Boolean {
        return runCatching {
            val launchIntent = pm.getLaunchIntentForPackage(packageName) ?: return false
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }
}

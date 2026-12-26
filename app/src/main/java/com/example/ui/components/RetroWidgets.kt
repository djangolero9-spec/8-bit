package com.example.ui.components

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.PlacedWidgetEntity
import com.example.model.SystemTelemetry
import com.example.model.WidgetType
import com.example.ui.theme.RetroColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PlacedWidgetItem(
    widget: PlacedWidgetEntity,
    telemetry: SystemTelemetry,
    visibleAppsCount: Int,
    quickNoteText: String,
    batterySaver: Boolean,
    appWidgetHost: AppWidgetHost?,
    appWidgetManager: AppWidgetManager?,
    onEditNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (WidgetType.fromId(widget.widgetType)) {
        WidgetType.CLOCK -> RetroClockWidget(
            batterySaver = batterySaver,
            heightDp = widget.heightDp,
            telemetry = telemetry,
            modifier = modifier,
        )
        WidgetType.BATTERY -> RetroBatteryWidget(
            telemetry = telemetry,
            batterySaver = batterySaver,
            heightDp = widget.heightDp,
            modifier = modifier,
        )
        WidgetType.SYSTEM -> RetroSystemWidget(
            telemetry = telemetry,
            visibleAppsCount = visibleAppsCount,
            batterySaver = batterySaver,
            heightDp = widget.heightDp,
            modifier = modifier,
        )
        WidgetType.NOTE -> RetroNoteWidget(
            noteText = quickNoteText,
            batterySaver = batterySaver,
            heightDp = widget.heightDp,
            onClick = onEditNote,
            modifier = modifier,
        )
        WidgetType.ANDROID_WIDGET -> AndroidAppWidgetFrame(
            appWidgetId = widget.appWidgetId,
            heightDp = widget.heightDp,
            batterySaver = batterySaver,
            appWidgetHost = appWidgetHost,
            appWidgetManager = appWidgetManager,
            modifier = modifier,
        )
    }
}

@Composable
private fun RetroClockWidget(
    batterySaver: Boolean,
    heightDp: Int,
    telemetry: SystemTelemetry,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Efficient minute-based clock updates via ACTION_TIME_TICK (no tight polling loops).
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                nowMillis = System.currentTimeMillis()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val dateObj = remember(nowMillis) { Date(nowMillis) }
    val hourStr = remember(dateObj) { SimpleDateFormat("HH", Locale.getDefault()).format(dateObj) }
    val minStr = remember(dateObj) { SimpleDateFormat("mm", Locale.getDefault()).format(dateObj) }
    val dateStr = remember(dateObj) {
        SimpleDateFormat("EEE d MMM", Locale.forLanguageTag("es-ES")).format(dateObj).uppercase()
    }

    val colonAlpha = if (batterySaver) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "clock_colon")
        val a by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "colon_alpha",
        )
        a
    }

    val palette = RetroColors
    PixelCard(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = heightDp.dp),
        batterySaver = batterySaver,
        contentPadding = 14.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.onSurface.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .border(1.dp, palette.outline)
                        .background(palette.background)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = if (telemetry.isDefaultLauncher) "HOME OK" else telemetry.networkLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onBackground,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = hourStr,
                    style = MaterialTheme.typography.displayLarge,
                    color = palette.primary,
                )
                Text(
                    text = ":",
                    style = MaterialTheme.typography.displayLarge,
                    color = palette.primary,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .alpha(colonAlpha),
                )
                Text(
                    text = minStr,
                    style = MaterialTheme.typography.displayLarge,
                    color = palette.primary,
                )
            }
        }
    }
}

@Composable
private fun RetroBatteryWidget(
    telemetry: SystemTelemetry,
    batterySaver: Boolean,
    heightDp: Int,
    modifier: Modifier = Modifier,
) {
    val palette = RetroColors
    PixelCard(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = heightDp.dp),
        batterySaver = batterySaver,
        contentPadding = 12.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (telemetry.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryFull,
                        contentDescription = "Estado de batería",
                        tint = palette.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (telemetry.isCharging) "CARGANDO" else "BATERÍA",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onSurface,
                    )
                }
                Text(
                    text = "${telemetry.batteryPercent}% · ${String.format(Locale.US, "%.1f°C", telemetry.batteryTempC)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.primary,
                )
            }
            PixelProgressBar(
                progress = telemetry.batteryPercent / 100f,
                segments = 12,
                fillColor = if (telemetry.batteryPercent <= 15 && !palette.isDark) palette.onBackground else palette.primary,
            )
        }
    }
}

@Composable
private fun RetroSystemWidget(
    telemetry: SystemTelemetry,
    visibleAppsCount: Int,
    batterySaver: Boolean,
    heightDp: Int,
    modifier: Modifier = Modifier,
) {
    val palette = RetroColors
    val usedRatio = if (telemetry.totalStorageGb > 0f) {
        ((telemetry.totalStorageGb - telemetry.freeStorageGb) / telemetry.totalStorageGb).coerceIn(0f, 1f)
    } else {
        0f
    }
    PixelCard(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = heightDp.dp),
        batterySaver = batterySaver,
        contentPadding = 12.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Memory,
                        contentDescription = "Almacenamiento",
                        tint = palette.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "MEM ${String.format(Locale.US, "%.1f", telemetry.freeStorageGb)}GB LIBRE",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onSurface,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Wifi,
                        contentDescription = "Red",
                        tint = palette.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "${telemetry.networkLabel} · $visibleAppsCount APPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primary,
                    )
                }
            }
            PixelProgressBar(progress = usedRatio, segments = 10)
        }
    }
}

@Composable
private fun RetroNoteWidget(
    noteText: String,
    batterySaver: Boolean,
    heightDp: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = RetroColors
    PixelCard(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = heightDp.dp)
            .clickable(onClick = onClick),
        batterySaver = batterySaver,
        backgroundColor = palette.surfaceAlt,
        contentPadding = 12.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = ">> NOTA RÁPIDA",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.primary,
                )
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Editar nota rápida",
                    tint = palette.onSurface,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = noteText,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AndroidAppWidgetFrame(
    appWidgetId: Int?,
    heightDp: Int,
    batterySaver: Boolean,
    appWidgetHost: AppWidgetHost?,
    appWidgetManager: AppWidgetManager?,
    modifier: Modifier = Modifier,
) {
    val palette = RetroColors
    PixelCard(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp),
        batterySaver = batterySaver,
        backgroundColor = palette.surface,
        contentPadding = 6.dp,
    ) {
        val info = remember(appWidgetId, appWidgetManager) {
            if (appWidgetId != null && appWidgetManager != null) {
                runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
            } else {
                null
            }
        }
        if (appWidgetId != null && info != null && appWidgetHost != null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val hostView = appWidgetHost.createView(ctx, appWidgetId, info)
                    hostView.setAppWidget(appWidgetId, info)
                    FrameLayout(ctx).apply {
                        addView(
                            hostView,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            ),
                        )
                    }
                },
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Widgets,
                        contentDescription = "Widget de Android no disponible",
                        tint = palette.onSurface.copy(alpha = 0.7f),
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = "WIDGET ANDROID NO ENLAZADO",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onSurface.copy(alpha = 0.7f),
                    )
                }
            }
        }
    }
}

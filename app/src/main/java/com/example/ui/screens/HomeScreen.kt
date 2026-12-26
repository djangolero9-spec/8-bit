package com.example.ui.screens

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppEntry
import com.example.ui.components.PixelButton
import com.example.ui.components.PixelCard
import com.example.ui.components.PixelDivider
import com.example.ui.components.PixelIconView
import com.example.ui.components.PlacedWidgetItem
import com.example.ui.theme.RetroColors
import com.example.viewmodel.LauncherUiState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: LauncherUiState,
    appWidgetHost: AppWidgetHost?,
    appWidgetManager: AppWidgetManager?,
    onAppClick: (AppEntry) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onToggleBatterySaver: () -> Unit,
    onOpenAppsDrawer: () -> Unit,
    onOpenWidgetsManager: () -> Unit,
    onEditQuickNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = RetroColors
    val batterySaver = state.settings.batterySaverEnabled
    val visibleWidgets = state.widgets.filter { it.visible }.sortedBy { it.position }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val gridColumns = if (maxWidth >= 600.dp) 6 else 4

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top handheld status bar
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "BITBOY OS",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.primary,
                        )
                        Text(
                            text = "${state.settings.themeId.displayName} · ${state.settings.iconGridSize.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onBackground.copy(alpha = 0.78f),
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .border(2.dp, if (batterySaver) palette.primary else palette.outline)
                                .background(if (batterySaver) palette.primary else palette.surface)
                                .testTag("quick_battery_saver_button")
                                .combinedClickable(
                                    onClick = onToggleBatterySaver,
                                    onLongClick = onToggleBatterySaver,
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (batterySaver) Icons.Filled.BatterySaver else Icons.Filled.ElectricBolt,
                                    contentDescription = "Alternar modo ahorro de batería",
                                    tint = if (batterySaver) palette.onPrimary else palette.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (batterySaver) "ECO" else stringResource(R.string.battery_saver_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (batterySaver) palette.onPrimary else palette.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // Widgets Section
            if (visibleWidgets.isNotEmpty()) {
                items(items = visibleWidgets, key = { "widget_${it.id}" }) { widget ->
                    PlacedWidgetItem(
                        widget = widget,
                        telemetry = state.telemetry,
                        visibleAppsCount = state.allApps.size,
                        quickNoteText = state.settings.quickNoteText,
                        batterySaver = batterySaver,
                        appWidgetHost = appWidgetHost,
                        appWidgetManager = appWidgetManager,
                        onEditNote = onEditQuickNote,
                    )
                }
            } else {
                item(key = "no_widgets") {
                    PixelCard(batterySaver = batterySaver) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "SIN WIDGETS ACTIVOS",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.onSurface,
                            )
                            PixelButton(
                                text = "+ AÑADIR",
                                onClick = onOpenWidgetsManager,
                                batterySaver = batterySaver,
                            )
                        }
                    }
                }
            }

            // Pinned Shortcuts Section Header
            item(key = "shortcuts_header") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = ">> ACCESOS DIRECTOS",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.primary,
                        )
                        Text(
                            text = "${state.allApps.size} APPS VISIBLES",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onBackground.copy(alpha = 0.75f),
                        )
                    }
                    PixelDivider()
                }
            }

            if (state.gridShortcuts.isEmpty()) {
                item(key = "empty_shortcuts") {
                    PixelCard(batterySaver = batterySaver, contentPadding = 16.dp) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.empty_shortcuts_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.primary,
                            )
                            Text(
                                text = stringResource(R.string.empty_shortcuts_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            PixelButton(
                                text = "ABRIR CAJÓN DE APPS",
                                selected = true,
                                onClick = onOpenAppsDrawer,
                                batterySaver = batterySaver,
                                tag = "empty_open_drawer_button",
                            )
                        }
                    }
                }
            } else {
                val rows = state.gridShortcuts.chunked(gridColumns)
                items(items = rows, key = { row -> "grid_row_${row.first().packageName}" }) { rowApps ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        for (app in rowApps) {
                            HomeShortcutTile(
                                app = app,
                                batterySaver = batterySaver,
                                onClick = { onAppClick(app) },
                                onLongClick = { onAppLongClick(app) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(gridColumns - rowApps.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Bottom spacing above dock
            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeShortcutTile(
    app: AppEntry,
    batterySaver: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = RetroColors
    Column(
        modifier = modifier
            .heightIn(min = 84.dp)
            .background(palette.surface.copy(alpha = if (batterySaver) 0.9f else 0.7f))
            .border(1.5.dp, palette.outline.copy(alpha = 0.75f))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .testTag("shortcut_tile_${app.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PixelIconView(
            bitmap = app.pixelIcon,
            contentDescription = app.displayLabel,
            size = 44.dp,
            framed = true,
        )
        Text(
            text = app.displayLabel,
            style = MaterialTheme.typography.labelSmall,
            color = palette.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

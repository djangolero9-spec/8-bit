package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PlacedWidgetEntity
import com.example.model.WidgetType
import com.example.ui.components.PixelButton
import com.example.ui.components.PixelCard
import com.example.ui.components.PixelDivider
import com.example.ui.theme.RetroColors
import com.example.viewmodel.LauncherUiState

@Composable
fun WidgetsManagerScreen(
    state: LauncherUiState,
    onAddBuiltIn: (WidgetType) -> Unit,
    onAddAndroidWidget: () -> Unit,
    onMoveWidget: (Long, Int) -> Unit,
    onResizeWidget: (PlacedWidgetEntity, Int) -> Unit,
    onRemoveWidget: (PlacedWidgetEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = RetroColors
    val batterySaver = state.settings.batterySaverEnabled
    val sortedWidgets = state.widgets.sortedBy { it.position }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("widgets_manager_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "GESTOR DE WIDGETS",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.primary,
                )
                Text(
                    text = "Combina módulos retro 8 bits con widgets reales de Android.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.onBackground.copy(alpha = 0.85f),
                )
            }
        }

        // Real Android AppWidgetHost picker button
        item(key = "android_picker_card") {
            PixelCard(
                batterySaver = batterySaver,
                backgroundColor = palette.surfaceAlt,
                borderColor = palette.primary,
                contentPadding = 14.dp,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Widgets,
                            contentDescription = "Widgets Android",
                            tint = palette.primary,
                        )
                        Text(
                            text = "WIDGETS DE ANDROID",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primary,
                        )
                    }
                    Text(
                        text = "Añade widgets instalados de otras apps (relojes, clima, música o tareas) dentro de un marco pixelado.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onSurface,
                    )
                    PixelButton(
                        text = "+ ELEGIR WIDGET ANDROID",
                        selected = true,
                        onClick = onAddAndroidWidget,
                        batterySaver = batterySaver,
                        tag = "add_android_widget_button",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item(key = "builtin_header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = ">> WIDGETS RETRO PROPIOS",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.primary,
                )
                PixelDivider()
            }
        }

        val builtInTypes = listOf(WidgetType.CLOCK, WidgetType.BATTERY, WidgetType.SYSTEM, WidgetType.NOTE)
        item(key = "builtin_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                builtInTypes.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { type ->
                            PixelCard(
                                batterySaver = batterySaver,
                                contentPadding = 10.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = type.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.primary,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = type.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.onSurface.copy(alpha = 0.8f),
                                        maxLines = 2,
                                    )
                                    PixelButton(
                                        text = "+ AÑADIR",
                                        onClick = { onAddBuiltIn(type) },
                                        batterySaver = batterySaver,
                                        tag = "add_widget_${type.id.lowercase()}",
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "active_header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = ">> ACTIVOS EN INICIO (${sortedWidgets.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.primary,
                )
                PixelDivider()
            }
        }

        if (sortedWidgets.isEmpty()) {
            item(key = "active_empty") {
                PixelCard(batterySaver = batterySaver) {
                    Text(
                        text = "No tienes widgets fijados todavía.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onSurface,
                    )
                }
            }
        } else {
            itemsIndexed(
                items = sortedWidgets,
                key = { _, w -> "mgr_widget_${w.id}" },
            ) { index, widget ->
                val type = WidgetType.fromId(widget.widgetType)
                PixelCard(batterySaver = batterySaver, contentPadding = 10.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${index + 1}. ${type.displayName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.primary,
                                )
                                Text(
                                    text = "Alto: ${widget.heightDp}dp" +
                                        if (widget.appWidgetId != null) " · ID #${widget.appWidgetId}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onSurface.copy(alpha = 0.78f),
                                )
                            }
                            IconButton(
                                onClick = { onRemoveWidget(widget) },
                                modifier = Modifier.testTag("remove_widget_${widget.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Eliminar widget",
                                    tint = palette.primary,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row {
                                IconButton(
                                    enabled = index > 0,
                                    onClick = { onMoveWidget(widget.id, -1) },
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowUpward,
                                        contentDescription = "Subir widget",
                                        tint = if (index > 0) palette.onSurface else palette.onSurface.copy(alpha = 0.3f),
                                    )
                                }
                                IconButton(
                                    enabled = index < sortedWidgets.lastIndex,
                                    onClick = { onMoveWidget(widget.id, 1) },
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDownward,
                                        contentDescription = "Bajar widget",
                                        tint = if (index < sortedWidgets.lastIndex) palette.onSurface else palette.onSurface.copy(alpha = 0.3f),
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onResizeWidget(widget, -20) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Remove,
                                        contentDescription = "Reducir alto del widget",
                                        tint = palette.onSurface,
                                    )
                                }
                                Text(
                                    text = "ALTO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onSurface,
                                )
                                IconButton(onClick = { onResizeWidget(widget, 20) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Aumentar alto del widget",
                                        tint = palette.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

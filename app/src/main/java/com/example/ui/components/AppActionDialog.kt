package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.AppEntry
import com.example.ui.theme.RetroColors

/**
 * RPG-style action dialog for customizing shortcuts (100% transparent: no hide option).
 */
@Composable
fun AppActionDialog(
    app: AppEntry,
    batterySaver: Boolean,
    onDismiss: () -> Unit,
    onLaunch: () -> Unit,
    onPinGrid: () -> Unit,
    onPinDock: () -> Unit,
    onUnpin: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onRename: (String) -> Unit,
    onOpenAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    val palette = RetroColors
    var renameMode by remember { mutableStateOf(false) }
    var draftName by remember(app.packageName) { mutableStateOf(app.displayLabel) }

    Dialog(onDismissRequest = onDismiss) {
        PixelCard(
            batterySaver = batterySaver,
            backgroundColor = palette.surface,
            borderColor = palette.primary,
            contentPadding = 16.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PixelIconView(
                        bitmap = app.pixelIcon,
                        contentDescription = app.displayLabel,
                        size = 44.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.displayLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primary,
                            maxLines = 2,
                        )
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onSurface.copy(alpha = 0.7f),
                            maxLines = 1,
                        )
                    }
                }

                PixelDivider()

                if (renameMode) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it.take(24) },
                        label = { Text("Nuevo nombre", style = MaterialTheme.typography.labelSmall) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rename_shortcut_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.primary,
                            unfocusedBorderColor = palette.outline,
                            focusedTextColor = palette.onSurface,
                            unfocusedTextColor = palette.onSurface,
                            cursorColor = palette.primary,
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PixelButton(
                            text = "CANCELAR",
                            onClick = { renameMode = false },
                            batterySaver = batterySaver,
                            modifier = Modifier.weight(1f),
                        )
                        PixelButton(
                            text = "GUARDAR",
                            selected = true,
                            onClick = {
                                onRename(draftName)
                                onDismiss()
                            },
                            batterySaver = batterySaver,
                            tag = "rename_save_button",
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    DialogMenuOption("> ABRIR APP") {
                        onLaunch()
                        onDismiss()
                    }
                    if (app.isPinnedGrid || app.isPinnedDock) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PixelButton(
                                text = "< MOVER",
                                onClick = { onMoveLeft() },
                                batterySaver = batterySaver,
                                modifier = Modifier.weight(1f),
                            )
                            PixelButton(
                                text = "MOVER >",
                                onClick = { onMoveRight() },
                                batterySaver = batterySaver,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        DialogMenuOption("> QUITAR DE INICIO") {
                            onUnpin()
                            onDismiss()
                        }
                    } else {
                        DialogMenuOption("> FIJAR EN ESCRITORIO") {
                            onPinGrid()
                            onDismiss()
                        }
                    }
                    if (!app.isPinnedDock) {
                        DialogMenuOption("> FIJAR EN DOCK") {
                            onPinDock()
                            onDismiss()
                        }
                    }
                    DialogMenuOption("> RENOMBRAR ETIQUETA") {
                        renameMode = true
                    }
                    DialogMenuOption("> INFO DEL SISTEMA") {
                        onOpenAppInfo()
                        onDismiss()
                    }
                    DialogMenuOption("> DESINSTALAR") {
                        onUninstall()
                        onDismiss()
                    }
                    PixelButton(
                        text = "CERRAR",
                        onClick = onDismiss,
                        batterySaver = batterySaver,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogMenuOption(label: String, onClick: () -> Unit) {
    val palette = RetroColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .border(1.dp, palette.outline.copy(alpha = 0.7f))
            .background(palette.background.copy(alpha = 0.45f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = palette.onBackground,
        )
    }
}

@Composable
fun QuickNoteDialog(
    initialNote: String,
    batterySaver: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val palette = RetroColors
    var text by remember(initialNote) { mutableStateOf(initialNote) }

    Dialog(onDismissRequest = onDismiss) {
        PixelCard(
            batterySaver = batterySaver,
            backgroundColor = palette.surface,
            borderColor = palette.primary,
            contentPadding = 16.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = ">> EDITAR NOTA RETRO",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.primary,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(180) },
                    minLines = 3,
                    maxLines = 5,
                    placeholder = { Text("Escribe tu recordatorio...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_note_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = palette.outline,
                        focusedTextColor = palette.onSurface,
                        unfocusedTextColor = palette.onSurface,
                        cursorColor = palette.primary,
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PixelButton(
                        text = "CANCELAR",
                        onClick = onDismiss,
                        batterySaver = batterySaver,
                        modifier = Modifier.weight(1f),
                    )
                    PixelButton(
                        text = "GUARDAR",
                        selected = true,
                        onClick = {
                            onSave(text.trim().ifEmpty { "¡MODO 8 BITS ACTIVO!" })
                            onDismiss()
                        },
                        batterySaver = batterySaver,
                        tag = "quick_note_save_button",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

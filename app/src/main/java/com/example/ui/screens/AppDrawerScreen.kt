package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.model.AppSortMode
import com.example.ui.components.PixelButton
import com.example.ui.components.PixelCard
import com.example.ui.components.PixelDivider
import com.example.ui.components.PixelIconView
import com.example.ui.theme.RetroColors
import com.example.viewmodel.LauncherUiState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    state: LauncherUiState,
    onSearchChange: (String) -> Unit,
    onSortChange: (AppSortMode) -> Unit,
    onAppClick: (AppEntry) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = RetroColors
    val batterySaver = state.settings.batterySaverEnabled

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 600.dp) 6 else 4

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Transparent Header (Zero hidden apps!)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "TODAS LAS APPS",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.primary,
                    )
                    Text(
                        text = "${state.filteredApps.size}/${state.allApps.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.onBackground,
                    )
                }
                Text(
                    text = stringResource(R.string.transparency_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onBackground.copy(alpha = 0.78f),
                )
            }

            // Retro Search Bar
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_apps_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.onSurface.copy(alpha = 0.6f),
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Buscar",
                        tint = palette.primary,
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = "Limpiar búsqueda",
                                tint = palette.primary,
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface,
                    focusedBorderColor = palette.primary,
                    unfocusedBorderColor = palette.outline,
                    focusedTextColor = palette.onSurface,
                    unfocusedTextColor = palette.onSurface,
                    cursorColor = palette.primary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_drawer_search"),
            )

            // Sort selector row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (mode in AppSortMode.entries) {
                    PixelButton(
                        text = mode.label,
                        selected = state.settings.sortMode == mode,
                        onClick = { onSortChange(mode) },
                        batterySaver = batterySaver,
                        tag = "sort_${mode.id}",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            PixelDivider()

            if (state.filteredApps.isEmpty()) {
                PixelCard(
                    batterySaver = batterySaver,
                    contentPadding = 20.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.empty_search_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.primary,
                        )
                        Text(
                            text = stringResource(R.string.empty_search_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        if (state.searchQuery.isNotEmpty()) {
                            PixelButton(
                                text = "LIMPIAR FILTRO",
                                selected = true,
                                onClick = { onSearchChange("") },
                                batterySaver = batterySaver,
                            )
                        }
                    }
                }
            } else {
                val rows = state.filteredApps.chunked(columns)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("app_drawer_grid"),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(items = rows, key = { r -> "drawer_row_${r.first().packageName}" }) { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            for (app in rowApps) {
                                DrawerAppTile(
                                    app = app,
                                    batterySaver = batterySaver,
                                    onClick = { onAppClick(app) },
                                    onLongClick = { onAppLongClick(app) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(columns - rowApps.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppTile(
    app: AppEntry,
    batterySaver: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = RetroColors
    val pinned = app.isPinnedGrid || app.isPinnedDock

    Box(
        modifier = modifier
            .heightIn(min = 90.dp)
            .background(palette.surface.copy(alpha = if (batterySaver) 0.9f else 0.78f))
            .border(1.5.dp, if (pinned) palette.primary else palette.outline.copy(alpha = 0.7f))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .testTag("drawer_app_${app.packageName}"),
    ) {
        if (pinned) {
            Icon(
                imageVector = Icons.Filled.PushPin,
                contentDescription = "Fijada en inicio",
                tint = palette.primary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(12.dp),
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PixelIconView(
                bitmap = app.pixelIcon,
                contentDescription = app.displayLabel,
                size = 46.dp,
                framed = true,
            )
            Text(
                text = app.displayLabel,
                style = MaterialTheme.typography.labelSmall,
                color = palette.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

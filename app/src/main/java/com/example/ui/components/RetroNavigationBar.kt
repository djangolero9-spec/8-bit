package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppEntry
import com.example.model.LauncherTab
import com.example.ui.theme.RetroColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RetroBottomDockAndNav(
    currentTab: LauncherTab,
    dockApps: List<AppEntry>,
    onSelectTab: (LauncherTab) -> Unit,
    onDockAppClick: (AppEntry) -> Unit,
    onDockAppLongClick: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = RetroColors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.surface)
            .border(width = 2.dp, color = palette.outline)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        // Show pinned quick dock apps cleanly while on Home tab
        if (currentTab == LauncherTab.HOME && dockApps.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceAlt)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                dockApps.take(4).forEach { app ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .combinedClickable(
                                onClick = { onDockAppClick(app) },
                                onLongClick = { onDockAppLongClick(app) },
                            )
                            .testTag("dock_app_${app.packageName}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        PixelIconView(
                            bitmap = app.pixelIcon,
                            contentDescription = app.displayLabel,
                            size = 44.dp,
                            framed = true,
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                PixelDivider()
            }
        }

        // Bottom Navigation tabs (48.dp+ touch targets)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            RetroNavItem(
                tab = LauncherTab.HOME,
                label = stringResource(R.string.tab_home),
                selected = currentTab == LauncherTab.HOME,
                onClick = { onSelectTab(LauncherTab.HOME) },
                modifier = Modifier.weight(1f),
            )
            RetroNavItem(
                tab = LauncherTab.APPS,
                label = stringResource(R.string.tab_apps),
                selected = currentTab == LauncherTab.APPS,
                onClick = { onSelectTab(LauncherTab.APPS) },
                modifier = Modifier.weight(1f),
            )
            RetroNavItem(
                tab = LauncherTab.WIDGETS,
                label = stringResource(R.string.tab_widgets),
                selected = currentTab == LauncherTab.WIDGETS,
                onClick = { onSelectTab(LauncherTab.WIDGETS) },
                modifier = Modifier.weight(1f),
            )
            RetroNavItem(
                tab = LauncherTab.SETTINGS,
                label = stringResource(R.string.tab_settings),
                selected = currentTab == LauncherTab.SETTINGS,
                onClick = { onSelectTab(LauncherTab.SETTINGS) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun RetroNavigationRail(
    currentTab: LauncherTab,
    onSelectTab: (LauncherTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = RetroColors
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(96.dp)
            .background(palette.surface)
            .border(2.dp, palette.outline)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RetroNavItem(
            tab = LauncherTab.HOME,
            label = stringResource(R.string.tab_home),
            selected = currentTab == LauncherTab.HOME,
            onClick = { onSelectTab(LauncherTab.HOME) },
            modifier = Modifier.fillMaxWidth(),
        )
        RetroNavItem(
            tab = LauncherTab.APPS,
            label = stringResource(R.string.tab_apps),
            selected = currentTab == LauncherTab.APPS,
            onClick = { onSelectTab(LauncherTab.APPS) },
            modifier = Modifier.fillMaxWidth(),
        )
        RetroNavItem(
            tab = LauncherTab.WIDGETS,
            label = stringResource(R.string.tab_widgets),
            selected = currentTab == LauncherTab.WIDGETS,
            onClick = { onSelectTab(LauncherTab.WIDGETS) },
            modifier = Modifier.fillMaxWidth(),
        )
        RetroNavItem(
            tab = LauncherTab.SETTINGS,
            label = stringResource(R.string.tab_settings),
            selected = currentTab == LauncherTab.SETTINGS,
            onClick = { onSelectTab(LauncherTab.SETTINGS) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun RetroNavItem(
    tab: LauncherTab,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = RetroColors
    val icon = when (tab) {
        LauncherTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
        LauncherTab.APPS -> if (selected) Icons.Filled.Apps else Icons.Outlined.Apps
        LauncherTab.WIDGETS -> if (selected) Icons.Filled.Widgets else Icons.Outlined.Widgets
        LauncherTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
    }
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .background(if (selected) palette.primary else palette.surface)
            .border(if (selected) 2.dp else 1.dp, if (selected) palette.primary else palette.outline.copy(alpha = 0.5f))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp)
            .testTag("nav_${tab.route}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) palette.onPrimary else palette.onSurface,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) palette.onPrimary else palette.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

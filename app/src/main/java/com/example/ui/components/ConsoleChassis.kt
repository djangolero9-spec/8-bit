package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppEntry
import com.example.model.ConsoleHardwareSpec
import com.example.model.DeckStyle
import com.example.model.LauncherTab
import com.example.model.ScreenTextureStyle
import com.example.ui.theme.RetroColors

/**
 * Wraps the whole viewport inside an authentic physical retro console shell:
 * molded plastic frame, recessed bezel, glowing LED power/battery indicator,
 * engraved console brand badge, and inner LCD/CRT screen texture.
 */
@Composable
fun ConsoleChassisFrame(
    batterySaver: Boolean,
    crtScanlinesEnabled: Boolean,
    crtIntensity: Float,
    modifier: Modifier = Modifier,
    bottomDeck: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = RetroColors
    val hw = palette.hardware
    val ledAlpha = if (batterySaver) {
        0.55f
    } else {
        val transition = rememberInfiniteTransition(label = "console_led")
        val a by transition.animateFloat(
            initialValue = 0.72f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
            label = "led_pulse",
        )
        a
    }

    val shellCorner = if (hw.deckStyle == DeckStyle.POCKET_CANDY) 18.dp else 6.dp
    val bezelCorner = when (hw.deckStyle) {
        DeckStyle.POCKET_CANDY -> 14.dp
        DeckStyle.CRT_TERMINAL_KEYS -> 8.dp
        else -> 4.dp
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(hw.shellColor)
            .drawBehind {
                if (!batterySaver) {
                    // Subtle molded plastic bevel highlight/shadow edges
                    drawRect(
                        color = hw.shellHighlight.copy(alpha = 0.55f),
                        topLeft = Offset.Zero,
                        size = Size(size.width, 4.dp.toPx()),
                    )
                    drawRect(
                        color = hw.shellHighlight.copy(alpha = 0.4f),
                        topLeft = Offset.Zero,
                        size = Size(3.dp.toPx(), size.height),
                    )
                    drawRect(
                        color = hw.shellShadow.copy(alpha = 0.5f),
                        topLeft = Offset(size.width - 4.dp.toPx(), 0f),
                        size = Size(4.dp.toPx(), size.height),
                    )
                    // Subtle texture lines on DMG / NES / VT-80 casing
                    if (hw.deckStyle == DeckStyle.CRT_TERMINAL_KEYS) {
                        var y = 0f
                        val step = 12.dp.toPx()
                        while (y < size.height) {
                            drawRect(
                                color = hw.shellShadow.copy(alpha = 0.16f),
                                topLeft = Offset(0f, y),
                                size = Size(size.width, 1.dp.toPx()),
                            )
                            y += step
                        }
                    }
                }
            }
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(
                start = if (batterySaver) 0.dp else 7.dp,
                end = if (batterySaver) 0.dp else 7.dp,
                top = if (batterySaver) 0.dp else 6.dp,
            ),
    ) {
        // Screen Bezel Housing
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(bezelCorner))
                .background(hw.bezelColor)
                .border(
                    width = if (batterySaver) 1.dp else 2.5.dp,
                    color = if (batterySaver) palette.outline else hw.shellShadow,
                    shape = RoundedCornerShape(bezelCorner),
                )
                .padding(
                    start = if (batterySaver) 2.dp else 8.dp,
                    end = if (batterySaver) 2.dp else 8.dp,
                    top = if (batterySaver) 4.dp else 6.dp,
                    bottom = if (batterySaver) 2.dp else 8.dp,
                ),
        ) {
            // Console Top Bezel Engraving & Glowing LED
            ConsoleTopBezelHeader(
                hw = hw,
                ledAlpha = ledAlpha,
                batterySaver = batterySaver,
            )

            Spacer(modifier = Modifier.height(if (batterySaver) 2.dp else 5.dp))

            // Active Display Glass Cavity
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(if (hw.deckStyle == DeckStyle.POCKET_CANDY) 8.dp else 2.dp))
                    .background(palette.background)
                    .border(
                        width = if (batterySaver) 1.dp else 2.dp,
                        color = Color.Black.copy(alpha = if (batterySaver) 0.5f else 0.65f),
                        shape = RoundedCornerShape(if (hw.deckStyle == DeckStyle.POCKET_CANDY) 8.dp else 2.dp),
                    ),
            ) {
                content()

                // Physical screen matrix texture overlay tailored to the active console
                ConsoleScreenTextureOverlay(
                    style = hw.screenTexture,
                    enabled = crtScanlinesEnabled,
                    intensity = crtIntensity,
                    batterySaver = batterySaver,
                )

                // Recessed inner glass shadow + top-left subtle sheen (hidden in Eco mode)
                if (!batterySaver) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val borderBrush = Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.22f), Color.Transparent),
                            startY = 0f,
                            endY = 12.dp.toPx(),
                        )
                        drawRect(brush = borderBrush, size = Size(size.width, 12.dp.toPx()))
                        // Delicate corner glass highlight for CRT/handheld glass feel
                        if (hw.deckStyle == DeckStyle.CRT_TERMINAL_KEYS || hw.deckStyle == DeckStyle.NES_CONTROLLER) {
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.05f),
                                topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                                size = Size(size.width - 6.dp.toPx(), size.height * 0.14f),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            )
                        }
                    }
                }
            }
        }

        // Bottom Console Control Deck (D-Pad, A/B, SELECT/START, Speaker Grille or Terminal Keys)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp, bottomStart = shellCorner, bottomEnd = shellCorner))
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            bottomDeck()
        }
    }
}

@Composable
private fun ConsoleTopBezelHeader(
    hw: ConsoleHardwareSpec,
    ledAlpha: Float,
    batterySaver: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left LED power / battery indicator
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (!batterySaver) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .alpha(ledAlpha * 0.45f)
                            .background(hw.ledColor, CircleShape),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .alpha(ledAlpha)
                        .background(hw.ledColor, CircleShape)
                        .border(1.dp, Color.Black.copy(alpha = 0.6f), CircleShape),
                )
            }
            Text(
                text = hw.ledLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                color = hw.bezelTextColor.copy(alpha = 0.9f),
                maxLines = 1,
            )
        }

        // Center authentic dual-accent bezel stripes + engraved console brand
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(hw.bezelAccentPrimary),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(hw.bezelAccentSecondary),
                )
            }
            Text(
                text = hw.consoleBrand,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, letterSpacing = 0.8.sp),
                color = hw.bezelTextColor,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(hw.bezelAccentPrimary),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(hw.bezelAccentSecondary),
                )
            }
        }

        // Right sub-label engraving (vent slits on VT-80 CRT)
        if (hw.deckStyle == DeckStyle.CRT_TERMINAL_KEYS && !batterySaver) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(4) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(8.dp)
                            .background(Color.Black.copy(alpha = 0.65f)),
                    )
                }
            }
        } else {
            Text(
                text = hw.consoleSubLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp),
                color = hw.bezelTextColor.copy(alpha = 0.72f),
                maxLines = 1,
            )
        }
    }
}

/**
 * Draws authentic display-specific sub-pixel textures:
 * - DMG LCD dot-matrix green grid
 * - NES Arcade thick horizontal CRT scanlines + radial glow
 * - VT-80 Phosphor Terminal fine amber scanlines + aperture grille
 * - Pocket Studio delicate backlit TFT pixel grid
 */
@Composable
private fun ConsoleScreenTextureOverlay(
    style: ScreenTextureStyle,
    enabled: Boolean,
    intensity: Float,
    batterySaver: Boolean,
) {
    if (!enabled || batterySaver) return

    val palette = RetroColors
    val clamped = intensity.coerceIn(0.1f, 1.0f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        when (style) {
            ScreenTextureStyle.LCD_DOT_MATRIX -> {
                val cell = 4.dp.toPx().coerceAtLeast(3f)
                val gridCol = Color(0xFF0F380F).copy(alpha = (0.14f * clamped).coerceIn(0.03f, 0.24f))
                var y = 0f
                while (y < size.height) {
                    drawRect(gridCol, Offset(0f, y), Size(size.width, 1f))
                    y += cell
                }
                var x = 0f
                while (x < size.width) {
                    drawRect(gridCol.copy(alpha = gridCol.alpha * 0.65f), Offset(x, 0f), Size(1f, size.height))
                    x += cell
                }
            }
            ScreenTextureStyle.ARCADE_CRT -> {
                val step = 3.5.dp.toPx().coerceAtLeast(3f)
                val lineCol = Color.Black.copy(alpha = (0.28f * clamped).coerceIn(0.08f, 0.42f))
                var y = 0f
                while (y < size.height) {
                    drawRect(lineCol, Offset(0f, y), Size(size.width, 1.2.dp.toPx().coerceAtLeast(1f)))
                    y += step
                }
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f * clamped)),
                        radius = maxOf(size.width, size.height) * 0.72f,
                    ),
                )
            }
            ScreenTextureStyle.PHOSPHOR_TERMINAL -> {
                val step = 3.dp.toPx().coerceAtLeast(2.5f)
                val lineCol = Color.Black.copy(alpha = (0.34f * clamped).coerceIn(0.10f, 0.46f))
                var y = 0f
                while (y < size.height) {
                    drawRect(lineCol, Offset(0f, y), Size(size.width, 1.dp.toPx()))
                    y += step
                }
                // Warm amber phosphor bloom vignette
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFB000).copy(alpha = 0.05f * clamped),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.36f * clamped),
                        ),
                        radius = maxOf(size.width, size.height) * 0.68f,
                    ),
                )
            }
            ScreenTextureStyle.TFT_FINE_GRID -> {
                val step = 5.dp.toPx().coerceAtLeast(4f)
                val lineCol = palette.outline.copy(alpha = (0.09f * clamped).coerceIn(0.02f, 0.14f))
                var y = 0f
                while (y < size.height) {
                    drawRect(lineCol, Offset(0f, y), Size(size.width, 1f))
                    y += step
                }
            }
        }
    }
}

/**
 * Interactive hardware bottom deck tailored to each console!
 * Every single D-Pad, A/B button, SELECT/START pill, and mechanical key triggers real navigation.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConsoleHardwareDeck(
    currentTab: LauncherTab,
    dockApps: List<AppEntry>,
    batterySaver: Boolean,
    onSelectTab: (LauncherTab) -> Unit,
    onBack: () -> Unit,
    onDockAppClick: (AppEntry) -> Unit,
    onDockAppLongClick: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = RetroColors
    val hw = palette.hardware

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(if (batterySaver) palette.surface else hw.shellColor)
            .padding(top = 6.dp, bottom = 6.dp, start = 6.dp, end = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Optional quick pinned Dock strip on Home tab
        if (currentTab == LauncherTab.HOME && dockApps.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(if (hw.deckStyle == DeckStyle.POCKET_CANDY) 10.dp else 2.dp))
                    .background(if (batterySaver) palette.surfaceAlt else hw.bezelColor.copy(alpha = 0.22f))
                    .border(
                        width = 1.5.dp,
                        color = if (batterySaver) palette.outline else hw.shellShadow.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(if (hw.deckStyle == DeckStyle.POCKET_CANDY) 10.dp else 2.dp),
                    )
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                dockApps.take(4).forEach { app ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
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
                            size = 40.dp,
                            framed = true,
                        )
                    }
                }
            }
        }

        if (batterySaver) {
            MinimalEcoDeckBar(currentTab = currentTab, onSelectTab = onSelectTab)
        } else {
            when (hw.deckStyle) {
                DeckStyle.DMG_HANDHELD -> DmgHandheldDeck(
                    hw = hw,
                    currentTab = currentTab,
                    onSelectTab = onSelectTab,
                    onBack = onBack,
                )
                DeckStyle.NES_CONTROLLER -> NesControllerDeck(
                    hw = hw,
                    currentTab = currentTab,
                    onSelectTab = onSelectTab,
                    onBack = onBack,
                )
                DeckStyle.CRT_TERMINAL_KEYS -> CrtTerminalKeyDeck(
                    hw = hw,
                    currentTab = currentTab,
                    onSelectTab = onSelectTab,
                    onBack = onBack,
                )
                DeckStyle.POCKET_CANDY -> PocketCandyDeck(
                    hw = hw,
                    currentTab = currentTab,
                    onSelectTab = onSelectTab,
                    onBack = onBack,
                )
            }
        }
    }
}

@Composable
private fun DmgHandheldDeck(
    hw: ConsoleHardwareSpec,
    currentTab: LauncherTab,
    onSelectTab: (LauncherTab) -> Unit,
    onBack: () -> Unit,
) {
    val tabs = LauncherTab.entries
    val currentIdx = tabs.indexOf(currentTab)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Classic DMG Cross D-Pad (Left/Right cycle tabs, Center goes Home)
        ConsoleDPad(
            hw = hw,
            onLeft = { onSelectTab(tabs[(currentIdx - 1 + tabs.size) % tabs.size]) },
            onRight = { onSelectTab(tabs[(currentIdx + 1) % tabs.size]) },
            onUp = { onSelectTab(LauncherTab.HOME) },
            onDown = { onSelectTab(LauncherTab.APPS) },
        )

        // Center tilted SELECT / START rubber pills (Widgets / Ajustes)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AngledRubberPill(
                label = "WIDGETS",
                tag = "nav_${LauncherTab.WIDGETS.route}",
                selected = currentTab == LauncherTab.WIDGETS,
                pillColor = hw.pillButtonColor,
                labelColor = Color(0xFF314C8C),
                onClick = { onSelectTab(LauncherTab.WIDGETS) },
            )
            AngledRubberPill(
                label = "AJUSTES",
                tag = "nav_${LauncherTab.SETTINGS.route}",
                selected = currentTab == LauncherTab.SETTINGS,
                pillColor = hw.pillButtonColor,
                labelColor = Color(0xFF314C8C),
                onClick = { onSelectTab(LauncherTab.SETTINGS) },
            )
        }

        // Right cluster: tilted magenta B (Back/Home) & A (Apps) + miniature speaker grille
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundActionButton(
                    label = "B",
                    sub = "INICIO",
                    color = hw.buttonBColor,
                    textColor = hw.buttonTextColor,
                    labelInk = Color(0xFF314C8C),
                    selected = currentTab == LauncherTab.HOME,
                    tag = "nav_${LauncherTab.HOME.route}",
                    onClick = {
                        if (currentTab != LauncherTab.HOME) onBack() else onSelectTab(LauncherTab.HOME)
                    },
                    modifier = Modifier.padding(top = 12.dp),
                )
                RoundActionButton(
                    label = "A",
                    sub = "APPS",
                    color = hw.buttonAColor,
                    textColor = hw.buttonTextColor,
                    labelInk = Color(0xFF314C8C),
                    selected = currentTab == LauncherTab.APPS,
                    tag = "nav_${LauncherTab.APPS.route}",
                    onClick = { onSelectTab(LauncherTab.APPS) },
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }
            SpeakerGrilleSlits(color = hw.speakerColor)
        }
    }
}

@Composable
private fun NesControllerDeck(
    hw: ConsoleHardwareSpec,
    currentTab: LauncherTab,
    onSelectTab: (LauncherTab) -> Unit,
    onBack: () -> Unit,
) {
    val tabs = LauncherTab.entries
    val currentIdx = tabs.indexOf(currentTab)

    // Iconic black recessed NES controller panel inside the gray shell
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF232429))
            .border(2.dp, Color(0xFF565963), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ConsoleDPad(
            hw = hw,
            onLeft = { onSelectTab(tabs[(currentIdx - 1 + tabs.size) % tabs.size]) },
            onRight = { onSelectTab(tabs[(currentIdx + 1) % tabs.size]) },
            onUp = { onSelectTab(LauncherTab.HOME) },
            onDown = { onSelectTab(LauncherTab.APPS) },
        )

        // Classic center light-gray Select / Start bezel box
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF9EA0A6))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = "SELECT · START",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp),
                color = Color(0xFFC82323),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NesFlatPill(
                    label = "WDG",
                    selected = currentTab == LauncherTab.WIDGETS,
                    tag = "nav_${LauncherTab.WIDGETS.route}",
                    onClick = { onSelectTab(LauncherTab.WIDGETS) },
                )
                NesFlatPill(
                    label = "CFG",
                    selected = currentTab == LauncherTab.SETTINGS,
                    tag = "nav_${LauncherTab.SETTINGS.route}",
                    onClick = { onSelectTab(LauncherTab.SETTINGS) },
                )
            }
        }

        // Red NES A/B buttons framed in classic light gray squares
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            NesSquareButton(
                label = "B",
                color = hw.buttonBColor,
                selected = currentTab == LauncherTab.HOME,
                tag = "nav_${LauncherTab.HOME.route}",
                onClick = { if (currentTab != LauncherTab.HOME) onBack() else onSelectTab(LauncherTab.HOME) },
            )
            NesSquareButton(
                label = "A",
                color = hw.buttonAColor,
                selected = currentTab == LauncherTab.APPS,
                tag = "nav_${LauncherTab.APPS.route}",
                onClick = { onSelectTab(LauncherTab.APPS) },
            )
        }
    }
}

@Composable
private fun CrtTerminalKeyDeck(
    hw: ConsoleHardwareSpec,
    currentTab: LauncherTab,
    onSelectTab: (LauncherTab) -> Unit,
    onBack: () -> Unit,
) {
    // Raised vintage mechanical keyboard function keys F1..F4
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1D1711))
            .border(2.dp, hw.shellHighlight.copy(alpha = 0.6f))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val keys = listOf(
            Triple(LauncherTab.HOME, "F1", "INICIO"),
            Triple(LauncherTab.APPS, "F2", "APPS"),
            Triple(LauncherTab.WIDGETS, "F3", "WDG"),
            Triple(LauncherTab.SETTINGS, "F4", "AJUS"),
        )
        keys.forEach { (tab, fn, label) ->
            val selected = currentTab == tab
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .background(if (selected) hw.buttonAColor else hw.pillButtonColor)
                    .border(2.dp, if (selected) Color(0xFFFFD166) else hw.shellHighlight)
                    .clickable {
                        if (tab == LauncherTab.HOME && currentTab != LauncherTab.HOME) onBack() else onSelectTab(tab)
                    }
                    .padding(vertical = 5.dp, horizontal = 4.dp)
                    .testTag("nav_${tab.route}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = fn,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 8.sp),
                    color = if (selected) Color(0xFF140E02) else hw.bezelTextColor,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = if (selected) Color(0xFF140E02) else hw.bezelTextColor.copy(alpha = 0.85f),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PocketCandyDeck(
    hw: ConsoleHardwareSpec,
    currentTab: LauncherTab,
    onSelectTab: (LauncherTab) -> Unit,
    onBack: () -> Unit,
) {
    val tabs = LauncherTab.entries
    val currentIdx = tabs.indexOf(currentTab)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ConsoleDPad(
            hw = hw,
            rounded = true,
            onLeft = { onSelectTab(tabs[(currentIdx - 1 + tabs.size) % tabs.size]) },
            onRight = { onSelectTab(tabs[(currentIdx + 1) % tabs.size]) },
            onUp = { onSelectTab(LauncherTab.HOME) },
            onDown = { onSelectTab(LauncherTab.APPS) },
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CandyCapsuleButton(
                    label = "WDG",
                    selected = currentTab == LauncherTab.WIDGETS,
                    bg = hw.pillButtonColor,
                    selectedBg = Color(0xFF7B5D87),
                    tag = "nav_${LauncherTab.WIDGETS.route}",
                    onClick = { onSelectTab(LauncherTab.WIDGETS) },
                )
                CandyCapsuleButton(
                    label = "CFG",
                    selected = currentTab == LauncherTab.SETTINGS,
                    bg = hw.pillButtonColor,
                    selectedBg = Color(0xFF7B5D87),
                    tag = "nav_${LauncherTab.SETTINGS.route}",
                    onClick = { onSelectTab(LauncherTab.SETTINGS) },
                )
            }
            PocketSpeakerDots(color = hw.speakerColor)
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundActionButton(
                label = "B",
                sub = "HOME",
                color = hw.buttonBColor,
                textColor = hw.buttonTextColor,
                labelInk = hw.bezelTextColor,
                selected = currentTab == LauncherTab.HOME,
                tag = "nav_${LauncherTab.HOME.route}",
                onClick = { if (currentTab != LauncherTab.HOME) onBack() else onSelectTab(LauncherTab.HOME) },
                modifier = Modifier.padding(top = 8.dp),
            )
            RoundActionButton(
                label = "A",
                sub = "APPS",
                color = hw.buttonAColor,
                textColor = hw.buttonTextColor,
                labelInk = hw.bezelTextColor,
                selected = currentTab == LauncherTab.APPS,
                tag = "nav_${LauncherTab.APPS.route}",
                onClick = { onSelectTab(LauncherTab.APPS) },
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
}

@Composable
private fun ConsoleDPad(
    hw: ConsoleHardwareSpec,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    rounded: Boolean = false,
) {
    val armShape = RoundedCornerShape(if (rounded) 8.dp else 3.dp)
    Box(
        modifier = Modifier.size(66.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Horizontal bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(armShape)
                .background(hw.dpadColor)
                .border(1.5.dp, hw.dpadAccent.copy(alpha = 0.7f), armShape),
        )
        // Vertical bar
        Box(
            modifier = Modifier
                .width(22.dp)
                .height(66.dp)
                .clip(armShape)
                .background(hw.dpadColor)
                .border(1.5.dp, hw.dpadAccent.copy(alpha = 0.7f), armShape),
        )
        // Center dimple
        Box(
            modifier = Modifier
                .size(14.dp)
                .background(hw.dpadAccent.copy(alpha = 0.35f), CircleShape),
        )
        // Interactive hit zones (kept generous around the cross)
        Box(modifier = Modifier.align(Alignment.CenterStart).size(26.dp, 48.dp).clickable(onClick = onLeft))
        Box(modifier = Modifier.align(Alignment.CenterEnd).size(26.dp, 48.dp).clickable(onClick = onRight))
        Box(modifier = Modifier.align(Alignment.TopCenter).size(30.dp, 26.dp).clickable(onClick = onUp))
        Box(modifier = Modifier.align(Alignment.BottomCenter).size(30.dp, 26.dp).clickable(onClick = onDown))
    }
}

@Composable
private fun RoundActionButton(
    label: String,
    sub: String,
    color: Color,
    textColor: Color,
    labelInk: Color,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(color, CircleShape)
                .border(
                    width = if (selected) 2.5.dp else 1.5.dp,
                    color = if (selected) Color.White.copy(alpha = 0.9f) else Color.Black.copy(alpha = 0.35f),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                color = textColor,
            )
        }
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.5.sp),
            color = labelInk,
            maxLines = 1,
        )
    }
}

@Composable
private fun AngledRubberPill(
    label: String,
    tag: String,
    selected: Boolean,
    pillColor: Color,
    labelColor: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .rotate(-22f)
                .width(38.dp)
                .height(12.dp)
                .background(if (selected) Color(0xFF0F380F) else pillColor, RoundedCornerShape(6.dp))
                .border(1.5.dp, if (selected) Color(0xFF9BBC0F) else Color.Black.copy(alpha = 0.35f), RoundedCornerShape(6.dp)),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.5.sp),
            color = labelColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun NesFlatPill(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(16.dp)
                .background(if (selected) Color(0xFFC82323) else Color(0xFF282A30), RoundedCornerShape(8.dp))
                .border(1.dp, Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.5.sp),
            color = Color(0xFF1E1F24),
        )
    }
}

@Composable
private fun NesSquareButton(
    label: String,
    color: Color,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFFBFC1C6))
            .border(1.dp, Color(0xFF565963), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(color, CircleShape)
                .border(if (selected) 2.5.dp else 1.5.dp, if (selected) Color.White else Color.Black.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun CandyCapsuleButton(
    label: String,
    selected: Boolean,
    bg: Color,
    selectedBg: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) selectedBg else bg)
                .border(1.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                color = if (selected) Color.White else Color(0xFF4A3552),
            )
        }
    }
}

@Composable
private fun SpeakerGrilleSlits(color: Color) {
    Canvas(
        modifier = Modifier
            .width(56.dp)
            .height(10.dp),
    ) {
        val count = 6
        val step = size.width / count
        for (i in 0 until count) {
            val startX = i * step + 4f
            drawLine(
                color = color.copy(alpha = 0.75f),
                start = Offset(startX + 4f, 0f),
                end = Offset(startX, size.height),
                strokeWidth = 2.dp.toPx(),
            )
        }
    }
}

@Composable
private fun PocketSpeakerDots(color: Color) {
    Canvas(
        modifier = Modifier
            .width(46.dp)
            .height(12.dp),
    ) {
        for (row in 0..1) {
            for (col in 0..4) {
                drawCircle(
                    color = color.copy(alpha = 0.65f),
                    radius = 1.6.dp.toPx(),
                    center = Offset(col * 9.dp.toPx() + 4.dp.toPx(), row * 6.dp.toPx() + 3.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun MinimalEcoDeckBar(
    currentTab: LauncherTab,
    onSelectTab: (LauncherTab) -> Unit,
) {
    val palette = RetroColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf(
            LauncherTab.HOME to ("INICIO" to Icons.Filled.Home),
            LauncherTab.APPS to ("APPS" to Icons.Filled.Apps),
            LauncherTab.WIDGETS to ("WDG" to Icons.Filled.Widgets),
            LauncherTab.SETTINGS to ("AJUS" to Icons.Filled.Settings),
        ).forEach { (tab, pair) ->
            val selected = currentTab == tab
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .background(if (selected) palette.primary else palette.surface)
                    .border(1.dp, palette.outline)
                    .clickable { onSelectTab(tab) }
                    .padding(vertical = 4.dp)
                    .testTag("nav_${tab.route}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = pair.second,
                    contentDescription = pair.first,
                    tint = if (selected) palette.onPrimary else palette.onSurface,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = pair.first,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = if (selected) palette.onPrimary else palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

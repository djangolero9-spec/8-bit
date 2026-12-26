package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.ColorMatchMode
import com.example.model.IconGridSize
import com.example.model.RetroPalettes
import com.example.model.RetroThemeId
import com.example.ui.components.PixelButton
import com.example.ui.components.PixelCard
import com.example.ui.components.PixelDivider
import com.example.ui.components.PixelSwitchRow
import com.example.ui.theme.RetroColors
import com.example.viewmodel.LauncherUiState

@Composable
fun SettingsScreen(
    state: LauncherUiState,
    onSelectTheme: (RetroThemeId) -> Unit,
    onSelectGridSize: (IconGridSize) -> Unit,
    onToggleBayer: (Boolean) -> Unit,
    onToggleOutline: (Boolean) -> Unit,
    onSelectMatchMode: (ColorMatchMode) -> Unit,
    onToggleBatterySaver: (Boolean) -> Unit,
    onToggleCrtScanlines: (Boolean) -> Unit,
    onChangeCrtIntensity: (Float) -> Unit,
    onToggleCrtBoot: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onChangeVolume: (Float) -> Unit,
    onTestSound: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = RetroColors
    val settings = state.settings
    val batterySaver = settings.batterySaverEnabled
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_retro_banner_1798264075512)
    } else {
        null
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Retro pixel banner header
        item(key = "banner") {
            PixelCard(
                batterySaver = batterySaver,
                contentPadding = 0.dp,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7.5f),
                ) {
                    AsyncImage(
                        model = R.drawable.img_retro_banner_1798264075512,
                        contentDescription = "Paisaje retro BitBoy Launcher",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = if (batterySaver) 0.58f else 0.28f)),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "BITBOY LAUNCHER",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(0xFF9BBC0F),
                        )
                        Text(
                            text = stringResource(R.string.transparency_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE8F5B5),
                        )
                    }
                }
            }
        }

        // Default launcher prompt
        item(key = "default_launcher") {
            PixelCard(
                batterySaver = batterySaver,
                borderColor = if (state.telemetry.isDefaultLauncher) palette.primary else palette.outline,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Home,
                            contentDescription = "Launcher predeterminado",
                            tint = palette.primary,
                        )
                        Text(
                            text = if (state.telemetry.isDefaultLauncher) {
                                stringResource(R.string.default_launcher_active)
                            } else {
                                stringResource(R.string.default_launcher_title)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primary,
                        )
                    }
                    Text(
                        text = stringResource(R.string.default_launcher_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onSurface,
                    )
                    PixelButton(
                        text = if (state.telemetry.isDefaultLauncher) "CAMBIAR LAUNCHER" else "CONFIGURAR COMO INICIO",
                        selected = !state.telemetry.isDefaultLauncher,
                        onClick = onSetDefaultLauncher,
                        batterySaver = batterySaver,
                        tag = "set_default_launcher_button",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Live Icon Quantization Preview (Antes -> Después)
        item(key = "icon_preview") {
            PixelCard(batterySaver = batterySaver, borderColor = palette.primary) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = ">> CONVERSIÓN DE ICONOS EN VIVO",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.primary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val orig = remember(state.previewOriginal) { state.previewOriginal?.asImageBitmap() }
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(palette.background)
                                    .border(2.dp, palette.outline)
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (orig != null) {
                                    Image(
                                        bitmap = orig,
                                        contentDescription = "Icono original antes de pixelar",
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            Text(
                                text = "ORIGINAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onSurface,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Convertido a",
                            tint = palette.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val pix = remember(state.previewPixelated) { state.previewPixelated?.asImageBitmap() }
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(palette.background)
                                    .border(2.dp, palette.primary)
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (pix != null) {
                                    Image(
                                        bitmap = pix,
                                        contentDescription = "Icono convertido a 8 bits",
                                        filterQuality = FilterQuality.None,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            Text(
                                text = "${settings.iconGridSize.label} BAYER",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.primary,
                            )
                        }
                    }

                    PixelDivider()

                    Text(
                        text = "Resolución de rejilla",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (size in IconGridSize.entries) {
                            PixelButton(
                                text = size.label,
                                selected = settings.iconGridSize == size,
                                onClick = { onSelectGridSize(size) },
                                batterySaver = batterySaver,
                                tag = "grid_${size.pixels}",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    PixelSwitchRow(
                        title = "Trama dithering Bayer 4×4",
                        subtitle = "Suaviza degradados con patrón clásico de consola.",
                        checked = settings.useBayerDither,
                        onCheckedChange = onToggleBayer,
                        tag = "toggle_bayer_dither",
                    )

                    PixelSwitchRow(
                        title = "Contorno pixel exterior",
                        subtitle = "Añade borde nítido de 1px alrededor de cada app.",
                        checked = settings.showIconOutline,
                        onCheckedChange = onToggleOutline,
                        tag = "toggle_icon_outline",
                    )

                    Text(
                        text = "Algoritmo de paleta",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.onSurface,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (mode in ColorMatchMode.entries) {
                            PixelButton(
                                text = mode.label,
                                selected = settings.colorMatchMode == mode,
                                onClick = { onSelectMatchMode(mode) },
                                batterySaver = batterySaver,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        // Theme Picker — Miniature physical console selector cards
        item(key = "theme_picker") {
            PixelCard(batterySaver = batterySaver) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = ">> ELIGE TU CONSOLA",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.primary,
                    )
                    for (theme in RetroThemeId.entries) {
                        val preview = RetroPalettes.get(theme, batterySaver = false)
                        val hw = preview.hardware
                        val selected = settings.themeId == theme
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 68.dp)
                                .background(if (selected) palette.primary.copy(alpha = 0.14f) else palette.background.copy(alpha = 0.35f))
                                .border(2.dp, if (selected) palette.primary else palette.outline)
                                .clickable { onSelectTheme(theme) }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("theme_${theme.id}"),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Miniature physical console thumbnail
                            Column(
                                modifier = Modifier
                                    .size(width = 48.dp, height = 56.dp)
                                    .background(hw.shellColor, androidx.compose.foundation.shape.RoundedCornerShape(if (theme == RetroThemeId.PASTEL_POCKET) 6.dp else 2.dp))
                                    .border(1.5.dp, hw.shellShadow, androidx.compose.foundation.shape.RoundedCornerShape(if (theme == RetroThemeId.PASTEL_POCKET) 6.dp else 2.dp))
                                    .padding(4.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                // Mini bezel + LED + mini screen
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(26.dp)
                                        .background(hw.bezelColor)
                                        .padding(2.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(3.dp)
                                            .align(Alignment.TopStart)
                                            .background(hw.ledColor, androidx.compose.foundation.shape.CircleShape),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(start = 5.dp, top = 2.dp, end = 2.dp, bottom = 2.dp)
                                            .background(preview.background)
                                            .border(1.dp, preview.primary.copy(alpha = 0.7f)),
                                    )
                                }
                                // Mini D-pad + A/B dots
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .background(hw.dpadColor),
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(hw.buttonBColor, androidx.compose.foundation.shape.CircleShape),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(hw.buttonAColor, androidx.compose.foundation.shape.CircleShape),
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = (if (selected) "> " else "") + theme.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) palette.primary else palette.onSurface,
                                    )
                                    Text(
                                        text = theme.eraYear,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.onSurface.copy(alpha = 0.65f),
                                    )
                                }
                                Text(
                                    text = theme.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onSurface.copy(alpha = 0.8f),
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(top = 2.dp),
                                ) {
                                    listOf(hw.shellColor, hw.bezelColor, preview.background, preview.primary, hw.buttonAColor).forEach { swatch ->
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .background(swatch)
                                                .border(1.dp, Color.Black.copy(alpha = 0.45f)),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Battery Saver Card
        item(key = "battery_saver") {
            PixelCard(
                batterySaver = batterySaver,
                borderColor = if (batterySaver) palette.primary else palette.outline,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BatterySaver,
                            contentDescription = "Ahorro de batería",
                            tint = palette.primary,
                        )
                        Text(
                            text = "AHORRO DE BATERÍA",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.primary,
                        )
                    }
                    PixelSwitchRow(
                        title = "Modo Ultra-Ahorro 8 bits",
                        subtitle = "Fondo oscuro plano, pausa scanlines, cursor y audio no esencial.",
                        checked = settings.batterySaverEnabled,
                        onCheckedChange = onToggleBatterySaver,
                        tag = "toggle_battery_saver",
                    )
                }
            }
        }

        // CRT Animations Card
        item(key = "crt_settings") {
            PixelCard(batterySaver = batterySaver) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = ">> ANIMACIONES CRT",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.primary,
                    )
                    PixelSwitchRow(
                        title = "Líneas scanlines y viñeta",
                        subtitle = if (batterySaver) "Pausado por modo ahorro de batería." else "Simula monitor CRT retro.",
                        checked = settings.crtScanlinesEnabled,
                        onCheckedChange = onToggleCrtScanlines,
                        tag = "toggle_crt_scanlines",
                    )
                    Text(
                        text = "Intensidad CRT: ${(settings.crtIntensity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onSurface,
                    )
                    Slider(
                        value = settings.crtIntensity,
                        onValueChange = onChangeCrtIntensity,
                        valueRange = 0.1f..1.0f,
                        enabled = settings.crtScanlinesEnabled && !batterySaver,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.primary,
                            activeTrackColor = palette.primary,
                            inactiveTrackColor = palette.outline.copy(alpha = 0.4f),
                        ),
                    )
                    PixelSwitchRow(
                        title = "Encendido CRT al iniciar",
                        subtitle = "Expansión horizontal de fósforo al abrir.",
                        checked = settings.crtBootAnimation,
                        onCheckedChange = onToggleCrtBoot,
                    )
                }
            }
        }

        // Chiptune Audio Card
        item(key = "audio_settings") {
            PixelCard(batterySaver = batterySaver) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VolumeUp,
                            contentDescription = "Audio chiptune",
                            tint = palette.primary,
                        )
                        Text(
                            text = "EFECTOS DE SONIDO 8 BITS",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.primary,
                        )
                    }
                    PixelSwitchRow(
                        title = "Sonidos chiptune clásicos",
                        subtitle = "Blips, selección y arpegio al abrir apps.",
                        checked = settings.soundEnabled,
                        onCheckedChange = onToggleSound,
                        tag = "toggle_sound",
                    )
                    Text(
                        text = "Volumen: ${(settings.soundVolume * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onSurface,
                    )
                    Slider(
                        value = settings.soundVolume,
                        onValueChange = onChangeVolume,
                        valueRange = 0f..1f,
                        enabled = settings.soundEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.primary,
                            activeTrackColor = palette.primary,
                            inactiveTrackColor = palette.outline.copy(alpha = 0.4f),
                        ),
                    )
                    PixelButton(
                        text = "PROBAR SONIDO",
                        onClick = onTestSound,
                        batterySaver = batterySaver,
                        tag = "test_sound_button",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item(key = "footer_space") {
            Box(modifier = Modifier.height(12.dp))
        }
    }
}

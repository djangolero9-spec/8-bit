package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.RetroColors

/**
 * Crisp double-bordered 8-bit panel with optional hard pixel drop shadow (disabled in battery saver).
 */
@Composable
fun PixelCard(
    modifier: Modifier = Modifier,
    batterySaver: Boolean = false,
    backgroundColor: Color = RetroColors.surface,
    borderColor: Color = RetroColors.outline,
    showShadow: Boolean = !batterySaver,
    contentPadding: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = RetroColors
    val hw = palette.hardware
    val shape = RoundedCornerShape(hw.cardCornerDp.dp)
    val shadowColor = when (hw.cardStyle) {
        com.example.model.ConsoleCardStyle.NES_ARCADE -> hw.bezelAccentPrimary.copy(alpha = 0.55f)
        com.example.model.ConsoleCardStyle.CRT_TERMINAL -> palette.primary.copy(alpha = 0.25f)
        com.example.model.ConsoleCardStyle.POCKET_SOFT -> hw.shellShadow.copy(alpha = 0.45f)
        com.example.model.ConsoleCardStyle.DMG_LCD -> palette.primary.copy(alpha = if (palette.isDark) 0.5f else 0.9f)
    }
    Box(
        modifier = modifier
            .then(
                if (showShadow) {
                    Modifier.drawBehind {
                        val px = if (hw.cardStyle == com.example.model.ConsoleCardStyle.CRT_TERMINAL) 2.dp.toPx() else 4.dp.toPx()
                        drawRoundRect(
                            color = shadowColor,
                            topLeft = Offset(px, px),
                            size = Size(size.width, size.height),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(hw.cardCornerDp.dp.toPx()),
                        )
                    }
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(backgroundColor)
            .border(
                width = if (hw.cardStyle == com.example.model.ConsoleCardStyle.CRT_TERMINAL) 1.5.dp else 2.dp,
                color = borderColor,
                shape = shape,
            )
            .padding(if (hw.cardStyle == com.example.model.ConsoleCardStyle.CRT_TERMINAL) 1.dp else 2.dp)
            .border(
                width = 1.dp,
                color = borderColor.copy(alpha = if (hw.cardStyle == com.example.model.ConsoleCardStyle.POCKET_SOFT) 0.35f else 0.45f),
                shape = shape,
            )
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Mechanical retro push button with 2.dp press displacement and >=48.dp touch target.
 */
@Composable
fun PixelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String? = null,
    selected: Boolean = false,
    batterySaver: Boolean = false,
    enabled: Boolean = true,
    leadingText: String? = null,
) {
    val palette = RetroColors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressOffset = if (pressed && !batterySaver) 2.dp else 0.dp

    val bg = when {
        !enabled -> palette.surface.copy(alpha = 0.5f)
        selected -> palette.primary
        else -> palette.surfaceAlt
    }
    val fg = when {
        !enabled -> palette.onSurface.copy(alpha = 0.4f)
        selected -> palette.onPrimary
        else -> palette.onSurface
    }
    val borderCol = if (selected) palette.primary else palette.outline

    Box(
        modifier = modifier
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .heightIn(min = 48.dp)
            .then(
                if (!batterySaver && !pressed && enabled) {
                    Modifier.drawBehind {
                        val px = 3.dp.toPx()
                        drawRect(
                            color = palette.primary.copy(alpha = if (palette.isDark) 0.45f else 0.85f),
                            topLeft = Offset(px, px),
                            size = Size(size.width, size.height),
                        )
                    }
                } else {
                    Modifier
                },
            )
            .offset { IntOffset(pressOffset.roundToPx(), pressOffset.roundToPx()) }
            .background(bg)
            .border(2.dp, borderCol)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = fg.copy(alpha = 0.25f)),
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingText != null) {
                Text(
                    text = leadingText,
                    style = MaterialTheme.typography.labelLarge,
                    color = fg,
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Displays a quantized 8-bit icon using nearest-neighbor scaling so every pixel remains razor sharp.
 */
@Composable
fun PixelIconView(
    bitmap: Bitmap?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    framed: Boolean = true,
) {
    val palette = RetroColors
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (framed) {
                    Modifier
                        .background(palette.background.copy(alpha = 0.65f))
                        .border(2.dp, palette.outline)
                        .padding(4.dp)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = contentDescription,
                filterQuality = FilterQuality.None,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize(0.65f)
                    .background(palette.primary),
            )
        }
    }
}

/**
 * Segmented LCD block progress bar (Game Boy HP/Battery bar aesthetic).
 */
@Composable
fun PixelProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    segments: Int = 10,
    fillColor: Color = RetroColors.primary,
    trackColor: Color = RetroColors.outline.copy(alpha = 0.25f),
) {
    val clamped = progress.coerceIn(0f, 1f)
    val filledCount = (clamped * segments).toInt()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(16.dp)
            .border(2.dp, RetroColors.outline)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (i in 0 until segments) {
            val active = i < filledCount || (clamped > 0f && i == 0)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .background(if (active) fillColor else trackColor),
            )
        }
    }
}

/**
 * Crisp retro switch row enforcing 48.dp minimum touch target.
 */
@Composable
fun PixelSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    tag: String? = null,
) {
    val palette = RetroColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .heightIn(min = 54.dp)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.onSurface.copy(alpha = 0.78f),
                )
            }
        }
        Row(
            modifier = Modifier
                .border(2.dp, if (checked) palette.primary else palette.outline)
                .background(if (checked) palette.primary else palette.background)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = if (checked) "[ON]" else "[OFF]",
                style = MaterialTheme.typography.labelMedium,
                color = if (checked) palette.onPrimary else palette.onBackground,
            )
        }
    }
}

/**
 * Non-interactive CRT scanline + subtle phosphor vignette + micro flicker overlay.
 * Automatically turns completely off when Battery Saver mode is enabled.
 */
@Composable
fun CrtOverlay(
    enabled: Boolean,
    intensity: Float,
    batterySaver: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled || batterySaver) return

    val palette = RetroColors
    val infiniteTransition = rememberInfiniteTransition(label = "crt_flicker")
    val flickerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "crt_alpha",
    )

    val clamped = intensity.coerceIn(0.1f, 1.0f)
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .alpha(flickerAlpha),
    ) {
        // Horizontal CRT scanlines every 4px
        val lineStep = 4.dp.toPx().coerceAtLeast(3f)
        val lineColor = palette.scanlineColor.copy(alpha = (palette.scanlineColor.alpha * clamped * 1.4f).coerceIn(0f, 0.42f))
        var y = 0f
        while (y < size.height) {
            drawRect(
                color = lineColor,
                topLeft = Offset(0f, y),
                size = Size(size.width, 1.3.dp.toPx().coerceAtLeast(1f)),
            )
            y += lineStep
        }

        // Subtle CRT edge vignette
        val vignetteBrush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                Color.Transparent,
                Color.Black.copy(alpha = (0.28f * clamped).coerceIn(0.05f, 0.35f)),
            ),
            center = Offset(size.width / 2f, size.height / 2f),
            radius = maxOf(size.width, size.height) * 0.72f,
        )
        drawRect(brush = vignetteBrush)
    }
}

/**
 * CRT horizontal beam expand boot animation shown once when enabled and not in Battery Saver.
 */
@Composable
fun CrtBootWrapper(
    shouldAnimate: Boolean,
    onFinished: () -> Unit,
    content: @Composable () -> Unit,
) {
    val scaleY = remember { Animatable(if (shouldAnimate) 0.015f else 1f) }
    val scaleX = remember { Animatable(if (shouldAnimate) 0.25f else 1f) }
    val alpha = remember { Animatable(if (shouldAnimate) 0.4f else 1f) }

    LaunchedEffect(shouldAnimate) {
        if (shouldAnimate) {
            scaleX.animateTo(1f, animationSpec = tween(220, easing = FastOutSlowInEasing))
            alpha.animateTo(1f, animationSpec = tween(180))
            scaleY.animateTo(1f, animationSpec = tween(340, easing = FastOutSlowInEasing))
            onFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RetroColors.background)
            .graphicsLayer {
                this.scaleX = scaleX.value
                this.scaleY = scaleY.value
                this.alpha = alpha.value
            },
    ) {
        content()
    }
}

/**
 * Tiny LCD pixel dot divider used between retro headers and content rows.
 */
@Composable
fun PixelDivider(modifier: Modifier = Modifier) {
    val color = RetroColors.outline.copy(alpha = 0.65f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp),
    ) {
        val dot = 4.dp.toPx()
        var x = 0f
        while (x < size.width) {
            drawRect(color = color, topLeft = Offset(x, 0f), size = Size(dot * 0.65f, dot * 0.65f))
            x += dot
        }
    }
}
